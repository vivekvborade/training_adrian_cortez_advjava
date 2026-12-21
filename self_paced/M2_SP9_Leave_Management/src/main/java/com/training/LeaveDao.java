package com.training;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

// The model's data access for leave requests. Every rule about WHO may change a request
// is written into the SQL itself (WHERE employee_id = ? / manager_id = ? AND status = 'PENDING'),
// so even a hand-made request can't change someone else's leave.
public class LeaveDao {
    private static final String SELECT = """
            SELECT r.id, e.full_name AS employee_name, r.type, r.from_date, r.to_date, r.days, r.reason,
                   r.status, r.manager_comment, d.full_name AS decided_by_name, r.created_at
            FROM leave_request r
            JOIN leave_employee e ON e.id = r.employee_id
            LEFT JOIN leave_employee d ON d.id = r.decided_by
            """;

    private final DataSource dataSource;

    public LeaveDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // Saves a request in a transaction. Locking the employee's row first means two requests
    // sent at the same moment are checked one after the other, so they can't both pass the
    // overlap check.
    public int apply(int employeeId, LeaveValidator.Result leave, String reason) throws SQLException, LeaveException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lock = connection.prepareStatement(
                        "SELECT id FROM leave_employee WHERE id = ? AND role = 'EMPLOYEE' FOR UPDATE")) {
                    lock.setInt(1, employeeId);
                    try (ResultSet row = lock.executeQuery()) {
                        if (!row.next()) {
                            throw new LeaveException("Only employees can apply for leave.");
                        }
                    }
                }
                try (PreparedStatement overlap = connection.prepareStatement("""
                        SELECT from_date, to_date FROM leave_request
                        WHERE employee_id = ? AND status IN ('PENDING', 'APPROVED')
                          AND from_date <= ? AND to_date >= ?
                        LIMIT 1""")) {
                    overlap.setInt(1, employeeId);
                    overlap.setDate(2, Date.valueOf(leave.to()));
                    overlap.setDate(3, Date.valueOf(leave.from()));
                    try (ResultSet row = overlap.executeQuery()) {
                        if (row.next()) {
                            throw new LeaveException("Those dates overlap your leave from " + LeaveRequest.format(row.getDate(1).toLocalDate())
                                    + " to " + LeaveRequest.format(row.getDate(2).toLocalDate()) + ", which is pending or approved.");
                        }
                    }
                }
                int id;
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO leave_request (employee_id, type, from_date, to_date, days, reason)
                        VALUES (?, ?, ?, ?, ?, ?) RETURNING id""")) {
                    insert.setInt(1, employeeId);
                    insert.setString(2, leave.type().name());
                    insert.setDate(3, Date.valueOf(leave.from()));
                    insert.setDate(4, Date.valueOf(leave.to()));
                    insert.setInt(5, leave.days());
                    insert.setString(6, reason);
                    try (ResultSet row = insert.executeQuery()) {
                        row.next();
                        id = row.getInt(1);
                    }
                }
                connection.commit();
                return id;
            } catch (SQLException | LeaveException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    public List<LeaveRequest> findByEmployee(int employeeId) throws SQLException {
        return query(SELECT + "WHERE r.employee_id = ? ORDER BY r.from_date DESC, r.id DESC", employeeId);
    }

    // the requests from this manager's own team that are waiting for a decision
    public List<LeaveRequest> findPendingForManager(int managerId) throws SQLException {
        return query(SELECT + "WHERE e.manager_id = ? AND r.status = 'PENDING' ORDER BY r.from_date, r.id", managerId);
    }

    // the team's 20 most recent decisions
    public List<LeaveRequest> findDecidedForManager(int managerId) throws SQLException {
        return query(SELECT + "WHERE e.manager_id = ? AND r.status IN ('APPROVED', 'REJECTED') "
                + "ORDER BY r.decided_at DESC LIMIT 20", managerId);
    }

    public int countPending(int employeeId) throws SQLException {
        return count("SELECT COUNT(*) FROM leave_request WHERE employee_id = ? AND status = 'PENDING'", employeeId);
    }

    public int countPendingForManager(int managerId) throws SQLException {
        return count("""
                SELECT COUNT(*) FROM leave_request r JOIN leave_employee e ON e.id = r.employee_id
                WHERE e.manager_id = ? AND r.status = 'PENDING'""", managerId);
    }

    // only your own request, and only while it is still pending
    public boolean cancel(int requestId, int employeeId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement update = connection.prepareStatement(
                     "UPDATE leave_request SET status = 'CANCELLED' WHERE id = ? AND employee_id = ? AND status = 'PENDING'")) {
            update.setInt(1, requestId);
            update.setInt(2, employeeId);
            return update.executeUpdate() == 1;
        }
    }

    // Only a PENDING request from the manager's OWN team can be decided. Checking and changing
    // in one UPDATE also means two managers' clicks can't both decide the same request.
    public boolean decide(int requestId, int managerId, LeaveStatus decision, String comment) throws SQLException {
        if (decision != LeaveStatus.APPROVED && decision != LeaveStatus.REJECTED) {
            throw new IllegalArgumentException("a decision is APPROVED or REJECTED");
        }
        try (Connection connection = dataSource.getConnection();
             PreparedStatement update = connection.prepareStatement("""
                     UPDATE leave_request
                     SET status = ?, decided_by = ?, decided_at = now(), manager_comment = ?
                     WHERE id = ? AND status = 'PENDING'
                       AND employee_id IN (SELECT id FROM leave_employee WHERE manager_id = ?)""")) {
            update.setString(1, decision.name());
            update.setInt(2, managerId);
            update.setString(3, comment == null || comment.isBlank() ? null : comment.strip());
            update.setInt(4, requestId);
            update.setInt(5, managerId);
            return update.executeUpdate() == 1;
        }
    }

    private List<LeaveRequest> query(String sql, int id) throws SQLException {
        try (Connection connection = dataSource.getConnection(); PreparedStatement select = connection.prepareStatement(sql)) {
            select.setInt(1, id);
            try (ResultSet rows = select.executeQuery()) {
                List<LeaveRequest> list = new ArrayList<>();
                while (rows.next()) {
                    Timestamp created = rows.getTimestamp("created_at");
                    list.add(new LeaveRequest(rows.getInt("id"), rows.getString("employee_name"),
                            LeaveType.valueOf(rows.getString("type")), rows.getDate("from_date").toLocalDate(),
                            rows.getDate("to_date").toLocalDate(), rows.getInt("days"), rows.getString("reason"),
                            LeaveStatus.valueOf(rows.getString("status")), rows.getString("manager_comment"),
                            rows.getString("decided_by_name"), created.toLocalDateTime()));
                }
                return list;
            }
        }
    }

    private int count(String sql, int id) throws SQLException {
        try (Connection connection = dataSource.getConnection(); PreparedStatement select = connection.prepareStatement(sql)) {
            select.setInt(1, id);
            try (ResultSet row = select.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        }
    }
}
