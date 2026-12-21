package com.training;

import java.sql.ResultSet;
import java.sql.SQLException;

public class ProductMapper implements RowMapper<Product> {
    @Override
    public Product map(ResultSet row) throws SQLException {
        return new Product(row.getInt("id"), row.getInt("category_id"), row.getString("name"),
                row.getBigDecimal("price"), row.getInt("quantity"));
    }
}
