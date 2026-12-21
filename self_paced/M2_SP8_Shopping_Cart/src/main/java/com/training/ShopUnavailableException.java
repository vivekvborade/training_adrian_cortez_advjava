package com.training;

// The database couldn't be set up when the app started
class ShopUnavailableException extends Exception {
    ShopUnavailableException() {
        super("The shop is not available right now. Please try again later.");
    }
}
