package com.training;

public class DuplicateEmailException extends Exception {
    public DuplicateEmailException() {
        super("That email is already registered.");
    }
}
