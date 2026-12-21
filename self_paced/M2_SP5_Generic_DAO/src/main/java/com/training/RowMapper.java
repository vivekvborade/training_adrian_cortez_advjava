package com.training;

import java.sql.ResultSet;
import java.sql.SQLException;

// Turns the current row of a ResultSet into an object. Kept separate from the DAOs,
// so the code that reads columns is in one place for each type.
@FunctionalInterface
public interface RowMapper<T> {
    T map(ResultSet row) throws SQLException;
}
