package com.training;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

// The same five operations for any kind of object.
//   T  = the object (Category, Product)
//   ID = the type of its id (Integer here)
public interface GenericDao<T, ID> {
    T save(T entity) throws SQLException;                // inserts it and returns it with its new id

    boolean update(T entity) throws SQLException;        // false if the id doesn't exist

    Optional<T> findById(ID id) throws SQLException;

    List<T> findAll() throws SQLException;

    boolean deleteById(ID id) throws SQLException;       // false if the id doesn't exist
}
