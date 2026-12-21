package com.training;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import javax.sql.DataSource;
import org.postgresql.ds.PGSimpleDataSource;

// The DataSource from db.properties, and the three tables
public final class Database {
    private Database() {
    }

    public static DataSource fromProperties() throws SQLException {
        Properties settings = new Properties();
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new SQLException("db.properties not found. Copy db.properties.example to "
                        + "src/main/resources/db.properties, put in your own settings and rebuild the WAR.");
            }
            settings.load(in);
        } catch (IOException e) {
            throw new SQLException("could not read db.properties", e);
        }
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setURL(settings.getProperty("url"));
        dataSource.setUser(settings.getProperty("user"));
        dataSource.setPassword(settings.getProperty("password"));
        return dataSource;
    }

    // shop_ names are taken by SP5, so these start with cart_
    public static void createSchema(DataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS cart_product (
                        id    SERIAL        PRIMARY KEY,
                        name  VARCHAR(100)  NOT NULL UNIQUE,
                        price NUMERIC(10,2) NOT NULL CHECK (price > 0),
                        stock INT           NOT NULL CHECK (stock >= 0)
                    )""");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS cart_order (
                        id         SERIAL        PRIMARY KEY,
                        created_at TIMESTAMP     NOT NULL DEFAULT now(),
                        total      NUMERIC(12,2) NOT NULL
                    )""");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS cart_order_item (
                        order_id   INT           NOT NULL REFERENCES cart_order(id),
                        product_id INT           NOT NULL REFERENCES cart_product(id),
                        quantity   INT           NOT NULL CHECK (quantity > 0),
                        unit_price NUMERIC(10,2) NOT NULL,
                        PRIMARY KEY (order_id, product_id)
                    )""");
            // some products to start with, only if the table is empty
            statement.executeUpdate("""
                    INSERT INTO cart_product (name, price, stock)
                    SELECT * FROM (VALUES ('Laptop', 55999.00, 5), ('Wireless Mouse', 499.00, 40),
                                          ('USB-C Cable', 249.50, 100), ('Java Book', 799.50, 12),
                                          ('Headphones', 1899.00, 0)) AS v(name, price, stock)
                    WHERE NOT EXISTS (SELECT 1 FROM cart_product)""");
        }
    }

    static String explain(SQLException e) {
        String state = String.valueOf(e.getSQLState());
        if (state.startsWith("08")) {
            return "the shop can't reach its database right now.";
        }
        if (state.equals("28P01")) {
            return "wrong database user name or password. Check db.properties.";
        }
        return "a database error happened.";
    }
}
