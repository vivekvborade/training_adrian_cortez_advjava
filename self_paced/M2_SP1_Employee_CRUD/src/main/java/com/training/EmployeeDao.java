package com.training;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

// What the app can do with employees. The menu only knows this interface, not the SQL.
public interface EmployeeDao {
    Employee add(Employee employee) throws SQLException;                  // returns it with its new id

    boolean update(Employee employee) throws SQLException;               // false if the id doesn't exist

    boolean delete(int id) throws SQLException;                          // false if the id doesn't exist

    Optional<Employee> findById(int id) throws SQLException;

    List<Employee> findByDepartment(String department) throws SQLException;   // capitals don't matter

    List<String> departments() throws SQLException;                      // every department in use, once each
}
