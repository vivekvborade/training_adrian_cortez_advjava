package com.training;

import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;

public class ProductDao extends JdbcDao<Product, Integer> {
    public ProductDao(DataSource dataSource) {
        super(dataSource, "shop_product", new ProductMapper());
    }

    @Override
    public Product save(Product p) throws SQLException {
        int id = insertReturningId(
                "INSERT INTO shop_product (category_id, name, price, quantity) VALUES (?, ?, ?, ?) RETURNING id", s -> {
                    s.setInt(1, p.categoryId());
                    s.setString(2, p.name());
                    s.setBigDecimal(3, p.price());
                    s.setInt(4, p.quantity());
                });
        return p.withId(id);
    }

    @Override
    public boolean update(Product p) throws SQLException {
        return execute("UPDATE shop_product SET category_id = ?, name = ?, price = ?, quantity = ? WHERE id = ?", s -> {
            s.setInt(1, p.categoryId());
            s.setString(2, p.name());
            s.setBigDecimal(3, p.price());
            s.setInt(4, p.quantity());
            s.setInt(5, p.id());
        }) == 1;
    }

    // the "many" side of one-to-many: every product in one category
    public List<Product> findByCategory(int categoryId) throws SQLException {
        return query("SELECT * FROM shop_product WHERE category_id = ? ORDER BY name", s -> s.setInt(1, categoryId));
    }
}
