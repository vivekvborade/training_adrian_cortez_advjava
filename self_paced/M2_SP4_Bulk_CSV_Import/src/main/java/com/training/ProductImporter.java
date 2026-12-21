package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

// Puts products into the product_import table, in two different ways, so they can be timed.
public class ProductImporter {
    static final String INSERT =
            "INSERT INTO product_import (sku, name, category, price, quantity) VALUES (?, ?, ?, ?, ?)";

    private final Db db;

    public ProductImporter(Db db) {
        this.db = db;
    }

    // a table of its own, so it doesn't touch the "product" table from Day 24
    public void resetTable() throws SQLException {
        try (Connection connection = db.connect(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS product_import (
                        sku      VARCHAR(9)    PRIMARY KEY,
                        name     VARCHAR(100)  NOT NULL,
                        category VARCHAR(50)   NOT NULL,
                        price    NUMERIC(10,2) NOT NULL CHECK (price > 0),
                        quantity INT           NOT NULL CHECK (quantity >= 0)
                    )""");
            statement.executeUpdate("TRUNCATE product_import");
        }
    }

    // 1) One insert at a time. With auto-commit on (the default), every row is its own
    //    transaction: one trip to the database and one save to disk for each of the 10,000 rows.
    public void oneByOne(List<Product> products) throws SQLException {
        try (Connection connection = db.connect();
             PreparedStatement insert = connection.prepareStatement(INSERT)) {
            for (Product p : products) {
                fill(insert, p);
                insert.executeUpdate();
            }
        }
    }

    // 2) Batches. Rows are collected with addBatch() and sent 500 at a time with executeBatch(),
    //    and each chunk is committed once. Far fewer trips and saves.
    public void inBatches(List<Product> products, int chunkSize) throws SQLException {
        try (Connection connection = db.connect();
             PreparedStatement insert = connection.prepareStatement(INSERT)) {
            connection.setAutoCommit(false);
            try {
                int inBatch = 0;
                for (Product p : products) {
                    fill(insert, p);
                    insert.addBatch();
                    if (++inBatch == chunkSize) {
                        insert.executeBatch();
                        connection.commit();
                        inBatch = 0;
                    }
                }
                if (inBatch > 0) {                       // the last, smaller chunk
                    insert.executeBatch();
                    connection.commit();
                }
            } catch (SQLException e) {
                connection.rollback();                   // undo the chunk that failed
                throw e;
            }
        }
    }

    public int count() throws SQLException {
        try (Connection connection = db.connect(); Statement statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT COUNT(*) FROM product_import")) {
            rows.next();
            return rows.getInt(1);
        }
    }

    private static void fill(PreparedStatement insert, Product p) throws SQLException {
        insert.setString(1, p.sku());
        insert.setString(2, p.name());
        insert.setString(3, p.category());
        insert.setBigDecimal(4, p.price());
        insert.setInt(5, p.quantity());
    }
}
