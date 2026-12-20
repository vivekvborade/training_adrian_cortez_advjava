package com.training;

import java.util.Optional;

// a real version would read from a database; the test uses a mock instead
public interface UserRepository {
    Optional<User> findById(int id);
}
