package com.training;

// A cart change or checkout that was refused; the message is shown to the user
public class CartException extends Exception {
    public CartException(String message) {
        super(message);
    }
}
