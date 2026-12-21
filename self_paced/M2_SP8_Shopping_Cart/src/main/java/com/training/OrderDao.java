package com.training;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

public class OrderDao {
    private final DataSource dataSource;

    public OrderDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    // Checkout in ONE transaction:
    //   1. for each line: take the items out of stock (refused if there aren't enough)
    //   2. insert the order with its total
    //   3. insert one order item per line
    //   4. commit: all of it is saved together, or (rollback) none of it
    // Returns the new order's id.
    public int placeOrder(List<Cart.Line> lines) throws SQLException, CartException {
        if (lines.isEmpty()) {
            throw new CartException("Your cart is empty.");
        }
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                List<BigDecimal> prices = takeFromStock(connection, lines);
                BigDecimal total = BigDecimal.ZERO;
                for (int i = 0; i < lines.size(); i++) {
                    total = total.add(prices.get(i).multiply(BigDecimal.valueOf(lines.get(i).quantity())));
                }
                int orderId = insertOrder(connection, total);
                insertItems(connection, orderId, lines, prices);
                connection.commit();
                return orderId;
            } catch (SQLException | CartException | RuntimeException e) {
                // undo now: the stock goes back and no order rows are left. (Closing a connection
                // without commit() also throws the work away, but saying it is clearer and safer.)
                connection.rollback();
                throw e;
            }
        }
    }

    // "stock >= ?" in the same UPDATE: the check and the change happen together, so two people
    // buying the last Laptop at the same moment can't both get it. RETURNING gives today's price.
    private static List<BigDecimal> takeFromStock(Connection connection, List<Cart.Line> lines)
            throws SQLException, CartException {
        List<BigDecimal> prices = new ArrayList<>();
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE cart_product SET stock = stock - ? WHERE id = ? AND stock >= ? RETURNING price")) {
            for (Cart.Line line : lines) {
                update.setInt(1, line.quantity());
                update.setInt(2, line.productId());
                update.setInt(3, line.quantity());
                try (ResultSet rows = update.executeQuery()) {
                    if (!rows.next()) {
                        throw new CartException("Sorry, there aren't " + line.quantity() + " " + line.name()
                                + " in stock any more. Please change your cart.");
                    }
                    prices.add(rows.getBigDecimal(1));
                }
            }
        }
        return prices;
    }

    private static int insertOrder(Connection connection, BigDecimal total) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO cart_order (total) VALUES (?) RETURNING id")) {
            insert.setBigDecimal(1, total);
            try (ResultSet rows = insert.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private static void insertItems(Connection connection, int orderId, List<Cart.Line> lines, List<BigDecimal> prices)
            throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO cart_order_item (order_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)")) {
            for (int i = 0; i < lines.size(); i++) {
                insert.setInt(1, orderId);
                insert.setInt(2, lines.get(i).productId());
                insert.setInt(3, lines.get(i).quantity());
                insert.setBigDecimal(4, prices.get(i));
                insert.addBatch();
            }
            insert.executeBatch();                       // all items in one trip
        }
    }

    public Optional<Order> find(int id) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement order = connection.prepareStatement("SELECT created_at, total FROM cart_order WHERE id = ?");
             PreparedStatement items = connection.prepareStatement("""
                     SELECT p.name, i.quantity, i.unit_price
                     FROM cart_order_item i JOIN cart_product p ON p.id = i.product_id
                     WHERE i.order_id = ? ORDER BY p.name""")) {
            order.setInt(1, id);
            try (ResultSet row = order.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                items.setInt(1, id);
                List<Order.Item> list = new ArrayList<>();
                try (ResultSet rows = items.executeQuery()) {
                    while (rows.next()) {
                        list.add(new Order.Item(rows.getString(1), rows.getInt(2), rows.getBigDecimal(3)));
                    }
                }
                return Optional.of(new Order(id, row.getTimestamp(1).toLocalDateTime().withNano(0), row.getBigDecimal(2), list));
            }
        }
    }
}
