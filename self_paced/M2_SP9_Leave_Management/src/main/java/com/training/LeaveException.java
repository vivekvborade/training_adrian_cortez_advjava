package com.training;

// A request or decision that was refused; the message is shown to the user
public class LeaveException extends Exception {
    public LeaveException(String message) {
        super(message);
    }
}
