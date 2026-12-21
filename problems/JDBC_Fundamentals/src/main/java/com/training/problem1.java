package com.training;

import java.sql.Connection;
import java.sql.SQLException;

// 23.1: Connect to PostgreSQL from Java and print "Connected".
public class problem1 {
    public static void main(String[] args) {
        // try-with-resources closes the connection for us, even if something fails
        try (Connection connection = Db.connect()) {
            System.out.println("Connected");
            System.out.println("Database: " + connection.getMetaData().getDatabaseProductName()
                    + " " + connection.getMetaData().getDatabaseProductVersion());
        } catch (SQLException e) {
            System.out.println("Could not connect: " + Db.explain(e));
        }
    }
}
