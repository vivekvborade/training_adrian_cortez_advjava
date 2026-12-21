package com.training;

// A transfer that was refused. Nothing was changed when this is thrown.
public class TransferException extends Exception {
    public TransferException(String message) {
        super(message);
    }
}
