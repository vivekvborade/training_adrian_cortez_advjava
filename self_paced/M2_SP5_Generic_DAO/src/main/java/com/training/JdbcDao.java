package com.training;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

// The parts of a DAO that are the same for every table: find by id, find all, delete, and
// running a query. CategoryDao and ProductDao only add their own INSERT and UPDATE.
public abstract class JdbcDao<T, ID> implements GenericDao<T, ID> {
    protected final DataSource dataSource;               // the HikariCP pool
    private final String table;
    private final RowMapper<T> mapper;

    protected JdbcDao(DataSource dataSource, String table, RowMapper<T> mapper) {
        this.dataSource = dataSource;
        this.table = table;                              // only ever a fixed name from our own code
        this.mapper = mapper;
    }

    @Override
    public Optional<T> findById(ID id) throws SQLException {
        List<T> found = query("SELECT * FROM " + table + " WHERE id = ?", s -> s.setObject(1, id));
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public List<T> findAll() throws SQLException {
        return query("SELECT * FROM " + table + " ORDER BY id", s -> { });
    }

    @Override
    public boolean deleteById(ID id) throws SQLException {
        return execute("DELETE FROM " + table + " WHERE id = ?", s -> s.setObject(1, id)) == 1;
    }

    // fills in the ? marks of a PreparedStatement
    @FunctionalInterface
    protected interface Binder {
        void bind(PreparedStatement statement) throws SQLException;
    }

    protected List<T> query(String sql, Binder binder) throws SQLException {
        try (Connection connection = dataSource.getConnection();      // borrowed from the pool
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                List<T> results = new ArrayList<>();
                while (rows.next()) {
                    results.add(mapper.map(rows));                    // the mapper turns the row into an object
                }
                return results;
            }
        }                                                             // close() gives the connection back
    }

    protected int execute(String sql, Binder binder) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            return statement.executeUpdate();
        }
    }

    // runs an INSERT ... RETURNING id and gives back the new id
    protected int insertReturningId(String sql, Binder binder) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            binder.bind(statement);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }
}
