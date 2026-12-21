package com.training;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import javax.sql.DataSource;

public class CategoryDao extends JdbcDao<Category, Integer> {
    public CategoryDao(DataSource dataSource) {
        super(dataSource, "shop_category", new CategoryMapper());
    }

    @Override
    public Category save(Category category) throws SQLException {
        int id = insertReturningId("INSERT INTO shop_category (name) VALUES (?) RETURNING id",
                s -> s.setString(1, category.name()));
        return new Category(id, category.name());
    }

    @Override
    public boolean update(Category category) throws SQLException {
        return execute("UPDATE shop_category SET name = ? WHERE id = ?", s -> {
            s.setString(1, category.name());
            s.setInt(2, category.id());
        }) == 1;
    }

    // calls the PostgreSQL function category_stock_value with a CallableStatement.
    // {? = call ...} is the standard JDBC way to write "call this function and give me its result".
    public BigDecimal stockValue(int categoryId) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             CallableStatement call = connection.prepareCall("{? = call category_stock_value(?)}")) {
            call.registerOutParameter(1, Types.NUMERIC);  // the first ? is the result
            call.setInt(2, categoryId);                   // the second ? is the argument
            call.execute();
            return call.getBigDecimal(1).setScale(2);
        }
    }
}
