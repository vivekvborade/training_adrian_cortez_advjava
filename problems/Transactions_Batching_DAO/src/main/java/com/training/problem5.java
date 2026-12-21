package com.training;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

// 24.5: Replace DriverManager with a HikariCP DataSource.
public class problem5 {
    static final int CONNECTIONS_TO_TIME = 50;

    public static void main(String[] args) {
        HikariConfig config = new HikariConfig();
        try {
            Properties settings = Db.settings();
            config.setJdbcUrl(settings.getProperty("url"));
            config.setUsername(settings.getProperty("user"));
            config.setPassword(settings.getProperty("password"));
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
            return;
        }
        config.setPoolName("StudentPool");
        config.setMaximumPoolSize(5);                    // at most 5 connections open at once
        config.setConnectionTimeout(5_000);              // give up after 5 seconds if none is free

        // the pool opens its connections once, and closes them when the program ends
        try (HikariDataSource pool = new HikariDataSource(config)) {
            compareSpeed(pool);

            // the same DAO and menu as problem4: only the connection source has changed
            StudentDao dao = new JdbcStudentDao(pool::getConnection);
            StudentMenu.run(dao);
        } catch (SQLException | RuntimeException e) {     // HikariCP reports start-up problems as RuntimeExceptions
            System.out.println("Error: " + (e instanceof SQLException sql ? Db.explain(sql) : e.getMessage()));
        }
    }

    // gets and closes 50 connections each way. With the pool, close() only hands the connection back.
    static void compareSpeed(HikariDataSource pool) throws SQLException {
        long start = System.nanoTime();
        for (int i = 0; i < CONNECTIONS_TO_TIME; i++) {
            try (Connection connection = Db.connect()) {
                connection.isValid(1);
            }
        }
        long driverManager = System.nanoTime() - start;

        start = System.nanoTime();
        for (int i = 0; i < CONNECTIONS_TO_TIME; i++) {
            try (Connection connection = pool.getConnection()) {
                connection.isValid(1);
            }
        }
        long hikari = System.nanoTime() - start;

        System.out.printf("%d connections with DriverManager: %,d ms%n", CONNECTIONS_TO_TIME, driverManager / 1_000_000);
        System.out.printf("%d connections from the pool     : %,d ms%n", CONNECTIONS_TO_TIME, hikari / 1_000_000);
    }
}
