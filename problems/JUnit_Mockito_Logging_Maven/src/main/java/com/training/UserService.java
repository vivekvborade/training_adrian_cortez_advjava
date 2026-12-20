package com.training;

public class UserService {
    private final UserRepository repository;

    // the repository is passed in, so a test can pass in a fake one
    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public String getUserName(int id) {
        return repository.findById(id)
                .map(User::name)
                .orElse("Unknown");
    }
}
