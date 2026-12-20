import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

// The menu: only asks questions and prints answers. The rules are in the classes below.
public class ParkingLotSystem {
    static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private final Scanner sc = new Scanner(System.in);
    private final ParkingLot lot = ParkingLot.getInstance();

    public static void main(String[] args) {
        new ParkingLotSystem().run();
    }

    void run() {
        System.out.println("PARKING LOT");
        try {
            while (true) {
                System.out.println();
                System.out.println("1) Park   2) Unpark   3) Show free slots   4) Exit");
                String choice = readLine("Choose an option: ");
                try {
                    switch (choice) {
                        case "1" -> park();
                        case "2" -> unpark();
                        case "3" -> lot.freeSlotsPerFloor().forEach(System.out::println);
                        case "4" -> {
                            System.out.println("Goodbye!");
                            return;
                        }
                        default -> System.out.println("Please choose 1, 2, 3 or 4.");
                    }
                } catch (ParkingException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        } catch (NoSuchElementException e) {             // for example Ctrl+Z
            System.out.println();
            System.out.println("Input closed. Goodbye!");
        }
    }

    private void park() throws ParkingException {
        Vehicle vehicle = VehicleFactory.create(readLine("Type (bike, car or truck): "), readLine("Plate: "));
        Ticket ticket = lot.park(vehicle, readTime("Entry time"));
        System.out.println("Parked " + vehicle + " in " + ticket.slot());
    }

    private void unpark() throws ParkingException {
        Receipt receipt = lot.unpark(readLine("Plate: "), readTime("Exit time"));
        System.out.println(receipt);
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private LocalDateTime readTime(String name) {
        while (true) {
            String text = readLine(name + " (YYYY-MM-DD HH:MM, or Enter for now): ");
            if (text.isEmpty()) {
                return LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
            }
            try {
                return LocalDateTime.parse(text, TIME);
            } catch (DateTimeParseException e) {
                System.out.println("Please enter a real date and time, like 2026-01-31 09:30.");
            }
        }
    }
}

// ---------- vehicles (Factory pattern) ----------

enum VehicleType {
    BIKE, CAR, TRUCK
}

abstract class Vehicle {
    private final String plate;

    Vehicle(String plate) {
        this.plate = plate;
    }

    abstract VehicleType type();

    String plate() {
        return plate;
    }

    @Override
    public String toString() {
        return type() + " " + plate;
    }
}

class Bike extends Vehicle {
    Bike(String plate) {
        super(plate);
    }

    @Override
    VehicleType type() {
        return VehicleType.BIKE;
    }
}

class Car extends Vehicle {
    Car(String plate) {
        super(plate);
    }

    @Override
    VehicleType type() {
        return VehicleType.CAR;
    }
}

class Truck extends Vehicle {
    Truck(String plate) {
        super(plate);
    }

    @Override
    VehicleType type() {
        return VehicleType.TRUCK;
    }
}

// the only place that decides which Vehicle class to create
final class VehicleFactory {
    private VehicleFactory() {
    }

    static Vehicle create(String type, String plate) throws ParkingException {
        String cleanPlate = cleanPlate(plate);
        return switch (type.trim().toLowerCase()) {
            case "bike" -> new Bike(cleanPlate);
            case "car" -> new Car(cleanPlate);
            case "truck" -> new Truck(cleanPlate);
            default -> throw new ParkingException("unknown vehicle type \"" + type + "\"");
        };
    }

    // "ab 12" and "AB12" are the same plate
    static String cleanPlate(String plate) throws ParkingException {
        String clean = plate.replaceAll("\\s+", "").toUpperCase();
        if (clean.isEmpty()) {
            throw new ParkingException("the plate can't be empty");
        }
        return clean;
    }
}

// ---------- fees (Strategy pattern) ----------

interface FeeStrategy {
    String name();

    long calculateFee(VehicleType type, LocalDateTime entry, LocalDateTime exit);
}

// charges for each hour, and part of an hour counts as a full one
class HourlyFee implements FeeStrategy {
    private static final Map<VehicleType, Long> RATES =
            Map.of(VehicleType.BIKE, 10L, VehicleType.CAR, 30L, VehicleType.TRUCK, 60L);

    @Override
    public String name() {
        return "Hourly";
    }

    @Override
    public long calculateFee(VehicleType type, LocalDateTime entry, LocalDateTime exit) {
        long minutes = Duration.between(entry, exit).toMinutes();
        long hours = Math.max(1, Math.ceilDiv(minutes, 60));     // at least 1 hour
        return hours * RATES.get(type);
    }
}

// charges one price for each calendar day, however long the vehicle stays that day
class FlatWeekendFee implements FeeStrategy {
    private static final Map<VehicleType, Long> RATES =
            Map.of(VehicleType.BIKE, 50L, VehicleType.CAR, 150L, VehicleType.TRUCK, 300L);

    @Override
    public String name() {
        return "Flat weekend";
    }

    @Override
    public long calculateFee(VehicleType type, LocalDateTime entry, LocalDateTime exit) {
        long days = ChronoUnit.DAYS.between(entry.toLocalDate(), exit.toLocalDate()) + 1;
        return days * RATES.get(type);
    }
}

// chooses a fee strategy from the day the vehicle came in
class FeeRules {
    private final FeeStrategy weekday;
    private final FeeStrategy weekend;

    FeeRules(FeeStrategy weekday, FeeStrategy weekend) {
        this.weekday = weekday;
        this.weekend = weekend;
    }

    FeeStrategy strategyFor(LocalDateTime entry) {
        DayOfWeek day = entry.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY ? weekend : weekday;
    }
}

// ---------- slots, tickets and receipts ----------

record Slot(int floor, VehicleType type, int number) {
    @Override
    public String toString() {
        return "floor " + floor + ", " + type + " slot " + number;
    }
}

record Ticket(Vehicle vehicle, Slot slot, LocalDateTime entry) {
}

record Receipt(Ticket ticket, LocalDateTime exit, String feeName, long fee) {
    @Override
    public String toString() {
        long minutes = Duration.between(ticket.entry(), exit).toMinutes();
        return String.join(System.lineSeparator(),
                "------------- RECEIPT -------------",
                "Vehicle : " + ticket.vehicle(),
                "Slot    : " + ticket.slot(),
                "Entry   : " + ticket.entry().format(ParkingLotSystem.TIME),
                "Exit    : " + exit.format(ParkingLotSystem.TIME),
                "Stayed  : " + minutes / 60 + " h " + minutes % 60 + " min",
                "Fee type: " + feeName,
                "To pay  : Rs " + String.format("%,d", fee),
                "-----------------------------------");
    }
}

// one floor: knows which of its slots are taken
class ParkingFloor {
    private final int number;
    private final Map<VehicleType, boolean[]> taken = new EnumMap<>(VehicleType.class);

    ParkingFloor(int number, Map<VehicleType, Integer> slotCounts) {
        this.number = number;
        slotCounts.forEach((type, count) -> taken.put(type, new boolean[count]));
    }

    // takes the first free slot of this type, or returns null if there isn't one
    Slot takeSlot(VehicleType type) {
        boolean[] slots = taken.get(type);
        for (int i = 0; i < slots.length; i++) {
            if (!slots[i]) {
                slots[i] = true;
                return new Slot(number, type, i + 1);
            }
        }
        return null;
    }

    void freeSlot(Slot slot) {
        taken.get(slot.type())[slot.number() - 1] = false;
    }

    private int freeCount(VehicleType type) {
        int free = 0;
        for (boolean isTaken : taken.get(type)) {
            if (!isTaken) {
                free++;
            }
        }
        return free;
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder("Floor " + number + ":");
        for (VehicleType type : VehicleType.values()) {
            text.append(String.format("  %s %d of %d free", type, freeCount(type), taken.get(type).length));
        }
        return text.toString();
    }
}

// ---------- the parking lot (Singleton pattern) ----------

final class ParkingLot {
    private static final int FLOORS = 3;
    private static final Map<VehicleType, Integer> SLOTS_PER_FLOOR =
            Map.of(VehicleType.BIKE, 3, VehicleType.CAR, 2, VehicleType.TRUCK, 1);

    private final List<ParkingFloor> floors = new ArrayList<>();
    private final Map<String, Ticket> ticketsByPlate = new HashMap<>();
    private final FeeRules feeRules = new FeeRules(new HourlyFee(), new FlatWeekendFee());

    private ParkingLot() {           // private: nobody else can make a second lot
        for (int i = 1; i <= FLOORS; i++) {
            floors.add(new ParkingFloor(i, SLOTS_PER_FLOOR));
        }
    }

    private static class Holder {    // loaded once, the first time getInstance() is called
        private static final ParkingLot INSTANCE = new ParkingLot();
    }

    static ParkingLot getInstance() {
        return Holder.INSTANCE;
    }

    // synchronized: two threads can't be given the same slot
    synchronized Ticket park(Vehicle vehicle, LocalDateTime entry) throws ParkingException {
        if (ticketsByPlate.containsKey(vehicle.plate())) {
            throw new ParkingException(vehicle.plate() + " is already parked");
        }
        for (ParkingFloor floor : floors) {              // lowest floor first
            Slot slot = floor.takeSlot(vehicle.type());
            if (slot != null) {
                Ticket ticket = new Ticket(vehicle, slot, entry);
                ticketsByPlate.put(vehicle.plate(), ticket);
                return ticket;
            }
        }
        throw new ParkingException("there are no free " + vehicle.type() + " slots");
    }

    synchronized Receipt unpark(String plate, LocalDateTime exit) throws ParkingException {
        String cleanPlate = VehicleFactory.cleanPlate(plate);
        Ticket ticket = ticketsByPlate.get(cleanPlate);
        if (ticket == null) {
            throw new ParkingException(cleanPlate + " is not parked here");
        }
        if (exit.isBefore(ticket.entry())) {
            throw new ParkingException("the exit time is before the entry time, "
                    + ticket.entry().format(ParkingLotSystem.TIME));
        }
        FeeStrategy strategy = feeRules.strategyFor(ticket.entry());
        long fee = strategy.calculateFee(ticket.vehicle().type(), ticket.entry(), exit);

        floors.get(ticket.slot().floor() - 1).freeSlot(ticket.slot());
        ticketsByPlate.remove(cleanPlate);
        return new Receipt(ticket, exit, strategy.name(), fee);
    }

    synchronized List<String> freeSlotsPerFloor() {
        return floors.stream().map(ParkingFloor::toString).toList();
    }
}

class ParkingException extends Exception {
    ParkingException(String message) {
        super(message);
    }
}
