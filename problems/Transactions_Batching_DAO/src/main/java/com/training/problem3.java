package com.training;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// 24.3: Insert 100 rows using a batch update.
public class problem3 {
    static final int ROWS = 100;

    public static void main(String[] args) {
        try (Connection connection = Db.connect()) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS product (
                            id    SERIAL        PRIMARY KEY,
                            name  VARCHAR(100)  NOT NULL,
                            price NUMERIC(10,2) NOT NULL
                        )""");
            }
            int before = countProducts(connection);

            connection.setAutoCommit(false);             // all 100 rows, or none
            try (PreparedStatement insert = connection.prepareStatement("INSERT INTO product (name, price) VALUES (?, ?)")) {
                for (int i = 1; i <= ROWS; i++) {
                    insert.setString(1, "Product " + i);
                    insert.setBigDecimal(2, new BigDecimal(i * 10).add(new BigDecimal("0.99")));
                    insert.addBatch();                   // saved up in Java, not sent yet
                }
                long start = System.nanoTime();
                int[] results = insert.executeBatch();   // all 100 sent to the database together
                connection.commit();
                long millis = (System.nanoTime() - start) / 1_000_000;

                System.out.println("Sent " + results.length + " inserts in one batch, in " + millis + " ms.");
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }

            System.out.println("Products before: " + before + ", after: " + countProducts(connection));
        } catch (SQLException e) {
            System.out.println("Error: " + Db.explain(e));
        }
    }

    static int countProducts(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT COUNT(*) FROM product")) {
            rows.next();
            return rows.getInt(1);
        }
    }
}
