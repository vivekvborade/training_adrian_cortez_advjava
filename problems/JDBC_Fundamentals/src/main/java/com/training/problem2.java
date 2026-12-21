package com.training;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// 23.2: Create a student table from Java code.
public class problem2 {
    static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS student (
                id    SERIAL       PRIMARY KEY,
                name  VARCHAR(100) NOT NULL,
                email VARCHAR(100) NOT NULL UNIQUE
            )""";

    public static void main(String[] args) {
        try (Connection connection = Db.connect();
             Statement statement = connection.createStatement()) {

            boolean existed = tableExists(connection);
            // a plain Statement is fine here: nothing in this SQL comes from the user
            statement.executeUpdate(CREATE_TABLE);
            System.out.println(existed ? "The student table already exists." : "Created the student table.");
        } catch (SQLException e) {
            System.out.println("Error: " + Db.explain(e));
        }
    }

    static boolean tableExists(Connection connection) throws SQLException {
        try (ResultSet tables = connection.getMetaData().getTables(null, null, "student", null)) {
            return tables.next();
        }
    }
}
