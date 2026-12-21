package com.training;

import java.sql.Connection;
import java.sql.SQLException;

// Where TransferService gets a connection from: Db::connect in the app and the tests.
@FunctionalInterface
public interface ConnectionSource {
    Connection get() throws SQLException;
}
