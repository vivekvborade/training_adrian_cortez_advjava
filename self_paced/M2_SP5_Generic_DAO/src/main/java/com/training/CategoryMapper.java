package com.training;

import java.sql.ResultSet;
import java.sql.SQLException;

public class CategoryMapper implements RowMapper<Category> {
    @Override
    public Category map(ResultSet row) throws SQLException {
        return new Category(row.getInt("id"), row.getString("name"));
    }
}
