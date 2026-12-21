package com.training;

import java.sql.Connection;
import java.sql.SQLException;

// Where the DAO gets its connections from. problem4 passes Db::connect (DriverManager),
// and problem5 passes a HikariCP pool. The DAO itself doesn't change.
@FunctionalInterface
public interface ConnectionSource {
    Connection get() throws SQLException;
}
