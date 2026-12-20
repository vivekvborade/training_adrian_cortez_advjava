import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;

public class SeatBookingSystem {
    static final int USERS = 100;
    static final int SEATS = 50;
    static final int WARM_UP_ROUNDS = 20;                // not timed: Java runs slowly at first
    static final int QUICK_ROUNDS = 200;
    static final int SLOW_ROUNDS = 5;

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        System.out.println(USERS + " users, " + SEATS + " seats, all booking at the same time");

        // one thread for each user, so they really do compete
        try (ExecutorService pool = Executors.newFixedThreadPool(USERS)) {
            Payment instant = () -> { };
            Payment slow = () -> Thread.sleep(2);

            System.out.println();
            System.out.println("TEST 1: instant payment (middle time of " + QUICK_ROUNDS + " rounds)");
            test(pool, "synchronized", SynchronizedBooking::new, instant, QUICK_ROUNDS);
            test(pool, "ReentrantLock", LockBooking::new, instant, QUICK_ROUNDS);
            test(pool, "ConcurrentHashMap", ConcurrentMapBooking::new, instant, QUICK_ROUNDS);

            System.out.println();
            System.out.println("TEST 2: payment takes about 2 ms (middle time of " + SLOW_ROUNDS + " rounds)");
            test(pool, "synchronized", SynchronizedBooking::new, slow, SLOW_ROUNDS);
            test(pool, "ReentrantLock", LockBooking::new, slow, SLOW_ROUNDS);
            test(pool, "ConcurrentHashMap", ConcurrentMapBooking::new, slow, SLOW_ROUNDS);

            System.out.println();
            System.out.println("FOR COMPARISON: no protection at all, payment takes about 2 ms");
            test(pool, "unprotected", UnprotectedBooking::new, slow, SLOW_ROUNDS);
        }

        System.out.println();
        System.out.println("""
                WHY THE TIMES DIFFER
                synchronized and ReentrantLock use one lock for the whole cinema. Only one user at a
                time can be inside book(), so the payments happen one after another.
                ConcurrentHashMap claims the seat in one safe step (putIfAbsent), and payment happens
                after that with no lock held, so many users can pay at the same time.
                When payment is instant there is almost nothing to wait for, so the times are tiny and
                the order can change from run to run.""");
    }

    // runs several rounds with a new, empty cinema each time, and prints one line of results
    static void test(ExecutorService pool, String name, Function<Payment, SeatBooking> maker,
                     Payment payment, int rounds) throws InterruptedException, ExecutionException {
        for (int i = 0; i < WARM_UP_ROUNDS; i++) {
            runRound(pool, maker.apply(() -> { }));
        }

        long[] times = new long[rounds];
        int worstDoubleBooked = 0;
        boolean alwaysFull = true;
        for (int i = 0; i < rounds; i++) {
            Result result = runRound(pool, maker.apply(payment));
            times[i] = result.nanos();
            worstDoubleBooked = Math.max(worstDoubleBooked, result.doubleBookings());
            alwaysFull &= result.seatsSold() == SEATS;
        }
        Arrays.sort(times);

        System.out.printf("  %-18s %9.3f ms   all %d seats sold: %-3s   double bookings: %s%n",
                name, times[rounds / 2] / 1_000_000.0, SEATS, alwaysFull ? "yes" : "NO",
                worstDoubleBooked == 0 ? "none" : "up to " + worstDoubleBooked + " IN ONE ROUND");
    }

    static Result runRound(ExecutorService pool, SeatBooking booking)
            throws InterruptedException, ExecutionException {
        CountDownLatch ready = new CountDownLatch(USERS);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<Integer>> futures = new ArrayList<>();
        for (int user = 1; user <= USERS; user++) {
            int id = user;
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();                           // everyone waits here for the start signal
                return findSeat(booking, id);
            }));
        }

        ready.await();
        long begin = System.nanoTime();
        start.countDown();

        // Count what the users were told, not what the booking system stored. If two users were
        // both told "seat 7 is yours", the system itself would only remember one of them.
        List<Integer> bookedSeats = new ArrayList<>();
        for (Future<Integer> future : futures) {
            int seat = future.get();
            if (seat != 0) {
                bookedSeats.add(seat);
            }
        }
        long nanos = System.nanoTime() - begin;

        int differentSeats = new HashSet<>(bookedSeats).size();
        return new Result(nanos, differentSeats, bookedSeats.size() - differentSeats);
    }

    // tries the user's favourite seat, then the ones after it; returns 0 if every seat is taken
    static int findSeat(SeatBooking booking, int user) throws InterruptedException {
        for (int i = 0; i < SEATS; i++) {
            int seat = (user + i) % SEATS + 1;
            if (booking.book(seat, user)) {
                return seat;
            }
        }
        return 0;
    }
}

record Result(long nanos, int seatsSold, int doubleBookings) {
}

interface Payment {
    void pay() throws InterruptedException;
}

interface SeatBooking {
    // returns true if this user got the seat, or false if it was already taken
    boolean book(int seat, int user) throws InterruptedException;
}

// 1. synchronized: Java locks this object for the whole method, and unlocks it at the end
class SynchronizedBooking implements SeatBooking {
    private final Map<Integer, Integer> userBySeat = new HashMap<>();
    private final Payment payment;

    SynchronizedBooking(Payment payment) {
        this.payment = payment;
    }

    @Override
    public synchronized boolean book(int seat, int user) throws InterruptedException {
        if (userBySeat.containsKey(seat)) {
            return false;
        }
        payment.pay();
        userBySeat.put(seat, user);
        return true;
    }
}

// 2. ReentrantLock: the same idea, but we lock and unlock it ourselves
class LockBooking implements SeatBooking {
    private final Map<Integer, Integer> userBySeat = new HashMap<>();
    private final ReentrantLock lock = new ReentrantLock();
    private final Payment payment;

    LockBooking(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean book(int seat, int user) throws InterruptedException {
        lock.lock();
        try {
            if (userBySeat.containsKey(seat)) {
                return false;
            }
            payment.pay();
            userBySeat.put(seat, user);
            return true;
        } finally {
            lock.unlock();           // always unlock, even if payment fails
        }
    }
}

// 3. ConcurrentHashMap: no lock of our own
class ConcurrentMapBooking implements SeatBooking {
    private final Map<Integer, Integer> userBySeat = new ConcurrentHashMap<>();
    private final Payment payment;

    ConcurrentMapBooking(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean book(int seat, int user) throws InterruptedException {
        // checks and stores in one step, and returns null only to the user who got the seat
        if (userBySeat.putIfAbsent(seat, user) != null) {
            return false;
        }
        boolean paid = false;
        try {
            payment.pay();           // the seat is already ours, so nobody has to wait for this
            paid = true;
        } finally {
            if (!paid) {
                userBySeat.remove(seat);                 // payment failed: free the seat again
            }
        }
        return true;
    }
}

// Broken on purpose: two users can both see a free seat before either of them stores it.
class UnprotectedBooking implements SeatBooking {
    private final int[] userBySeat = new int[SeatBookingSystem.SEATS + 1];       // 0 = free
    private final Payment payment;

    UnprotectedBooking(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean book(int seat, int user) throws InterruptedException {
        if (userBySeat[seat] != 0) {
            return false;
        }
        payment.pay();
        userBySeat[seat] = user;
        return true;
    }
}
