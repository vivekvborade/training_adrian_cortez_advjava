package com.training;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

// Makes the HikariCP pool from db.properties, and creates the tables and the function.
public final class Database {
    private Database() {
    }

    public static HikariDataSource pool() throws SQLException {
        Properties settings = new Properties();
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new SQLException("db.properties not found. Copy db.properties.example to "
                        + "src/main/resources/db.properties and put in your own settings.");
            }
            settings.load(in);
        } catch (IOException e) {
            throw new SQLException("could not read db.properties", e);
        }
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(settings.getProperty("url"));
        config.setUsername(settings.getProperty("user"));
        config.setPassword(settings.getProperty("password"));
        config.setPoolName("ShopPool");
        config.setMaximumPoolSize(5);
        config.setConnectionTimeout(5_000);
        try {
            return new HikariDataSource(config);
        } catch (RuntimeException e) {                   // HikariCP reports start-up problems this way
            throw new SQLException(e.getMessage(), "08001", e);
        }
    }

    // shop_ names, so these don't clash with the product tables from Day 24 and SP4
    public static void createSchema(javax.sql.DataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS shop_category (
                        id   SERIAL      PRIMARY KEY,
                        name VARCHAR(50) NOT NULL UNIQUE
                    )""");
            // one category has many products. By default PostgreSQL refuses to delete a category that still has products.
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS shop_product (
                        id          SERIAL        PRIMARY KEY,
                        category_id INT           NOT NULL REFERENCES shop_category(id),
                        name        VARCHAR(100)  NOT NULL,
                        price       NUMERIC(10,2) NOT NULL CHECK (price > 0),
                        quantity    INT           NOT NULL CHECK (quantity >= 0)
                    )""");
            // the stored function the app calls with CallableStatement
            statement.executeUpdate("""
                    CREATE OR REPLACE FUNCTION category_stock_value(p_category_id INT)
                    RETURNS NUMERIC
                    LANGUAGE sql STABLE
                    AS $$
                        SELECT COALESCE(SUM(price * quantity), 0)
                        FROM shop_product
                        WHERE category_id = p_category_id
                    $$""");
        }
    }

    static String explain(SQLException e) {
        return switch (String.valueOf(e.getSQLState())) {
            case "23503", "23001" -> "that category still has products. Delete or move them first.";
            case "23505" -> "that name is already used.";
            case "28P01" -> "wrong database user name or password. Check db.properties.";
            case "08001" -> "could not reach the database. Is PostgreSQL running, and is the url in db.properties right?";
            default -> e.getMessage();
        };
    }
}
