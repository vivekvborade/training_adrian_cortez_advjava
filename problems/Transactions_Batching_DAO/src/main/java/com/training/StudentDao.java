package com.training;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

// 24.4: what can be done with students. The rest of the program only knows this interface,
// not the SQL behind it.
public interface StudentDao {
    Student save(Student student) throws SQLException;          // returns the student with its new id

    Optional<Student> findById(int id) throws SQLException;     // empty if there is no such student

    List<Student> findAll() throws SQLException;

    boolean delete(int id) throws SQLException;                 // false if there was nothing to delete
}
