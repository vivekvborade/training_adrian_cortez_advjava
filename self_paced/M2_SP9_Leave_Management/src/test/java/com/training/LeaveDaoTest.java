package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Uses a real PostgreSQL database from db.properties, and EMPTIES the leave_ tables before every
// test, so point db.properties at a practice database. Skipped without db.properties.
class LeaveDaoTest {
    // the practice accounts, in the order they are created
    private static final int MEERA = 1, SURESH = 2, ADRIAN = 3, RAVI = 4, PRIYA = 5;
    private static DataSource db;
    private LeaveDao leaves;

    @BeforeAll
    static void connect() throws SQLException {
        try {
            db = Database.fromProperties();
            Database.createSchema(db);
        } catch (SQLException e) {
            assumeTrue(false, "skipped: " + e.getMessage());
        }
        run("TRUNCATE leave_request, leave_employee RESTART IDENTITY");
        new EmployeeDao(db).addPracticeAccountsIfEmpty();
    }

    @BeforeEach
    void noRequests() throws SQLException {
        run("TRUNCATE leave_request RESTART IDENTITY");
        leaves = new LeaveDao(db);
    }

    @Test
    void theAccountsAreInTheRightTeams() throws SQLException {
        EmployeeDao.Account adrian = new EmployeeDao(db).findByUsername("adrian").orElseThrow();
        assertEquals(ADRIAN, adrian.user().id());
        assertTrue(PasswordHasher.matches("java123".toCharArray(), adrian.passwordHash()));
        assertTrue(new EmployeeDao(db).findByUsername("meera").orElseThrow().user().isManager());
    }

    @Test
    void anEmployeeCanApplyAndSeeTheRequest() throws Exception {
        int id = leaves.apply(ADRIAN, leave("2027-03-01", "2027-03-05"), "Family wedding");

        List<LeaveRequest> mine = leaves.findByEmployee(ADRIAN);
        assertEquals(1, mine.size());
        assertEquals(id, mine.get(0).id());
        assertEquals(LeaveStatus.PENDING, mine.get(0).status());
        assertEquals(5, mine.get(0).days());
        assertEquals(1, leaves.countPending(ADRIAN));
    }

    @Test
    void overlappingDatesAreRefusedWhilePendingOrApproved() throws Exception {
        int first = leaves.apply(ADRIAN, leave("2027-03-01", "2027-03-05"), "Family wedding");

        assertThrows(LeaveException.class, () -> leaves.apply(ADRIAN, leave("2027-03-05", "2027-03-08"), "Trip"));
        assertTrue(leaves.decide(first, MEERA, LeaveStatus.APPROVED, ""));
        assertThrows(LeaveException.class, () -> leaves.apply(ADRIAN, leave("2027-02-26", "2027-03-01"), "Trip"));

        leaves.apply(RAVI, leave("2027-03-01", "2027-03-05"), "Same dates, other person");   // fine
        leaves.apply(ADRIAN, leave("2027-03-08", "2027-03-09"), "The day after");             // fine
    }

    @Test
    void aCancelledOrRejectedRequestFreesTheDates() throws Exception {
        int a = leaves.apply(ADRIAN, leave("2027-03-01", "2027-03-01"), "Doctor visit");
        assertTrue(leaves.cancel(a, ADRIAN));
        int b = leaves.apply(ADRIAN, leave("2027-03-01", "2027-03-01"), "Doctor visit");
        assertTrue(leaves.decide(b, MEERA, LeaveStatus.REJECTED, "Busy week"));

        leaves.apply(ADRIAN, leave("2027-03-01", "2027-03-01"), "Doctor visit, again");
    }

    @Test
    void aManagerCannotApply() {
        LeaveException e = assertThrows(LeaveException.class, () -> leaves.apply(MEERA, leave("2027-03-01", "2027-03-01"), "Rest"));
        assertEquals("Only employees can apply for leave.", e.getMessage());
    }

    @Test
    void onlyYourOwnPendingRequestCanBeCancelled() throws Exception {
        int id = leaves.apply(ADRIAN, leave("2027-03-01", "2027-03-02"), "Moving house");

        assertFalse(leaves.cancel(id, RAVI));                 // someone else's
        assertTrue(leaves.cancel(id, ADRIAN));
        assertFalse(leaves.cancel(id, ADRIAN));               // already cancelled
        assertEquals(LeaveStatus.CANCELLED, leaves.findByEmployee(ADRIAN).get(0).status());
    }

    @Test
    void aManagerSeesAndDecidesOnlyTheirOwnTeam() throws Exception {
        int adrians = leaves.apply(ADRIAN, leave("2027-03-01", "2027-03-02"), "Moving house");
        int priyas = leaves.apply(PRIYA, leave("2027-03-01", "2027-03-02"), "Exam");

        assertEquals(List.of(adrians), ids(leaves.findPendingForManager(MEERA)));
        assertEquals(List.of(priyas), ids(leaves.findPendingForManager(SURESH)));
        assertFalse(leaves.decide(priyas, MEERA, LeaveStatus.APPROVED, ""));    // not Meera's team
        assertFalse(leaves.decide(adrians, ADRIAN, LeaveStatus.APPROVED, ""));  // nobody reports to Adrian

        assertTrue(leaves.decide(adrians, MEERA, LeaveStatus.APPROVED, "Enjoy"));
        assertFalse(leaves.decide(adrians, MEERA, LeaveStatus.REJECTED, "Changed my mind"));  // already decided
        assertEquals(0, leaves.countPendingForManager(MEERA));

        LeaveRequest decided = leaves.findDecidedForManager(MEERA).get(0);
        assertEquals(LeaveStatus.APPROVED, decided.status());
        assertEquals("Meera Iyer", decided.decidedByName());
        assertEquals("Enjoy", decided.managerComment());
    }

    @Test
    void aCancelledRequestCannotBeDecided() throws Exception {
        int id = leaves.apply(ADRIAN, leave("2027-03-01", "2027-03-02"), "Moving house");
        leaves.cancel(id, ADRIAN);

        assertFalse(leaves.decide(id, MEERA, LeaveStatus.APPROVED, ""));
    }

    private static LeaveValidator.Result leave(String from, String to) {
        LocalDate f = LocalDate.parse(from), t = LocalDate.parse(to);
        return new LeaveValidator.Result(Map.of(), LeaveType.CASUAL, f, t, LeaveValidator.workingDays(f, t));
    }

    private static List<Integer> ids(List<LeaveRequest> requests) {
        return requests.stream().map(LeaveRequest::id).toList();
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            s.executeUpdate(sql);
        }
    }
}
