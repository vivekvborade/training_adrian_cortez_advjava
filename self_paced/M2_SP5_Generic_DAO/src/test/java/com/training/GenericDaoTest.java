package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.zaxxer.hikari.HikariDataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Uses a real PostgreSQL database from db.properties, and EMPTIES shop_category and shop_product
// before every test, so point db.properties at a practice database. Skipped without db.properties.
class GenericDaoTest {
    private static HikariDataSource pool;
    private CategoryDao categories;
    private ProductDao products;

    @BeforeAll
    static void openPool() {
        try {
            pool = Database.pool();
            Database.createSchema(pool);
        } catch (SQLException e) {
            assumeTrue(false, "skipped: " + e.getMessage());
        }
    }

    @AfterAll
    static void closePool() {
        if (pool != null) {
            pool.close();
        }
    }

    @BeforeEach
    void emptyTables() throws SQLException {
        try (Connection connection = pool.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("TRUNCATE shop_product, shop_category RESTART IDENTITY");
        }
        categories = new CategoryDao(pool);
        products = new ProductDao(pool);
    }

    @Test
    void savesAndFindsACategory() throws SQLException {
        Category saved = categories.save(new Category(0, "Books"));

        assertEquals(1, saved.id());
        assertEquals(saved, categories.findById(1).orElseThrow());
        assertTrue(categories.findById(99).isEmpty());
    }

    @Test
    void updatesAndDeletes() throws SQLException {
        Category books = categories.save(new Category(0, "Books"));
        Product p = products.save(new Product(0, books.id(), "Novel", new BigDecimal("250.00"), 3));

        assertTrue(products.update(new Product(p.id(), books.id(), "Novel", new BigDecimal("199.99"), 7)));
        assertEquals(new BigDecimal("199.99"), products.findById(p.id()).orElseThrow().price());
        assertFalse(products.update(new Product(99, books.id(), "Ghost", BigDecimal.ONE, 1)));

        assertTrue(products.deleteById(p.id()));
        assertFalse(products.deleteById(p.id()));        // already gone
        assertTrue(products.findAll().isEmpty());
    }

    @Test
    void findsTheProductsOfOneCategory() throws SQLException {
        Category a = categories.save(new Category(0, "A"));
        Category b = categories.save(new Category(0, "B"));
        products.save(new Product(0, a.id(), "Zebra toy", BigDecimal.TEN, 1));
        products.save(new Product(0, a.id(), "Apple", BigDecimal.ONE, 1));
        products.save(new Product(0, b.id(), "Other", BigDecimal.ONE, 1));

        List<String> names = products.findByCategory(a.id()).stream().map(Product::name).toList();

        assertEquals(List.of("Apple", "Zebra toy"), names);    // sorted by name
        assertEquals(3, products.findAll().size());
    }

    @Test
    void aCategoryWithProductsCannotBeDeleted() throws SQLException {
        Category a = categories.save(new Category(0, "A"));
        products.save(new Product(0, a.id(), "Thing", BigDecimal.ONE, 1));

        SQLException e = assertThrows(SQLException.class, () -> categories.deleteById(a.id()));
        assertEquals("23503", e.getSQLState());          // foreign key violation
        assertTrue(categories.findById(a.id()).isPresent());
    }

    @Test
    void theFunctionAddsUpPriceTimesQuantity() throws SQLException {
        Category a = categories.save(new Category(0, "A"));
        Category empty = categories.save(new Category(0, "Empty"));
        products.save(new Product(0, a.id(), "Laptop", new BigDecimal("55999.00"), 4));
        products.save(new Product(0, a.id(), "Mouse", new BigDecimal("499.50"), 3));

        assertEquals(new BigDecimal("225494.50"), categories.stockValue(a.id()));   // 223996 + 1498.50
        assertEquals(new BigDecimal("0.00"), categories.stockValue(empty.id()));
        assertEquals(new BigDecimal("0.00"), categories.stockValue(99));
    }

    @Test
    void aDuplicateCategoryNameIsRefused() throws SQLException {
        categories.save(new Category(0, "Books"));

        SQLException e = assertThrows(SQLException.class, () -> categories.save(new Category(0, "Books")));
        assertEquals("23505", e.getSQLState());
    }

    @Test
    void connectionsGoBackToThePool() throws SQLException {
        for (int i = 0; i < 50; i++) {                   // far more than the 5 connections in the pool
            categories.findAll();
        }
        assertEquals(0, pool.getHikariPoolMXBean().getActiveConnections());
    }
}
