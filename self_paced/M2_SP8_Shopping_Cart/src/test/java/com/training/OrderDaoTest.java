package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Uses a real PostgreSQL database from db.properties, and EMPTIES the cart_ tables before every
// test, so point db.properties at a practice database. Skipped without db.properties.
class OrderDaoTest {
    private static DataSource db;
    private OrderDao orders;

    @BeforeAll
    static void connect() {
        try {
            db = Database.fromProperties();
            Database.createSchema(db);
        } catch (SQLException e) {
            assumeTrue(false, "skipped: " + e.getMessage());
        }
    }

    // product 1: Laptop 55999.00 x5,  product 2: Cable 249.50 x100,  product 3: Book 799.50 x1
    @BeforeEach
    void freshData() throws SQLException {
        run("TRUNCATE cart_order_item, cart_order, cart_product RESTART IDENTITY");
        run("INSERT INTO cart_product (name, price, stock) VALUES ('Laptop', 55999.00, 5), ('Cable', 249.50, 100), ('Book', 799.50, 1)");
        orders = new OrderDao(db);
    }

    @Test
    void anOrderSavesEverythingAndTakesTheStock() throws Exception {
        int id = orders.placeOrder(List.of(line(1, "Laptop", 2), line(2, "Cable", 3)));

        Order order = orders.find(id).orElseThrow();
        assertEquals(new BigDecimal("112746.50"), order.total());       // 2 x 55999 + 3 x 249.50
        assertEquals(2, order.items().size());
        assertEquals(3, number("SELECT stock FROM cart_product WHERE id = 1"));
        assertEquals(97, number("SELECT stock FROM cart_product WHERE id = 2"));
    }

    // the rollback: the Laptop's stock is taken first, then the Book fails (only 1 left)
    @Test
    void notEnoughStockHalfwayRollsEverythingBack() {
        CartException e = assertThrows(CartException.class,
                () -> orders.placeOrder(List.of(line(1, "Laptop", 2), line(3, "Book", 2))));

        assertEquals("Sorry, there aren't 2 Book in stock any more. Please change your cart.", e.getMessage());
        assertEquals(5, number("SELECT stock FROM cart_product WHERE id = 1"));   // the 2 Laptops are back
        assertEquals(1, number("SELECT stock FROM cart_product WHERE id = 3"));
        assertEquals(0, number("SELECT COUNT(*) FROM cart_order"));
        assertEquals(0, number("SELECT COUNT(*) FROM cart_order_item"));
    }

    // a database error after the order row was inserted: the item insert breaks a foreign key
    @Test
    void aDatabaseErrorAfterTheOrderInsertRollsEverythingBack() throws SQLException {
        // a temporary rule: the stock update for product 2 works, but inserting its order item fails
        run("ALTER TABLE cart_order_item ADD CONSTRAINT test_no_cables CHECK (product_id <> 2)");
        try {
            assertThrows(SQLException.class, () -> orders.placeOrder(List.of(line(1, "Laptop", 1), line(2, "Cable", 1))));

            assertEquals(5, number("SELECT stock FROM cart_product WHERE id = 1"));
            assertEquals(100, number("SELECT stock FROM cart_product WHERE id = 2"));
            assertEquals(0, number("SELECT COUNT(*) FROM cart_order"));
        } finally {
            run("ALTER TABLE cart_order_item DROP CONSTRAINT test_no_cables");
        }
    }

    @Test
    void theOrderUsesTodaysPriceFromTheDatabase() throws Exception {
        run("UPDATE cart_product SET price = 199.00 WHERE id = 2");   // the price fell after it went in the cart

        int id = orders.placeOrder(List.of(line(2, "Cable", 2)));     // the cart still says 249.50

        assertEquals(new BigDecimal("398.00"), orders.find(id).orElseThrow().total());
    }

    @Test
    void anEmptyCartCantBeOrdered() {
        assertThrows(CartException.class, () -> orders.placeOrder(List.of()));
    }

    @Test
    void anUnknownOrderIsNotFound() throws SQLException {
        assertEquals(true, orders.find(999).isEmpty());
    }

    private static Cart.Line line(int productId, String name, int quantity) {
        return new Cart.Line(productId, name, new BigDecimal("249.50"), quantity);   // the cart's price isn't used
    }

    private static void run(String sql) throws SQLException {
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            s.executeUpdate(sql);
        }
    }

    private static int number(String sql) {
        try (Connection c = db.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
