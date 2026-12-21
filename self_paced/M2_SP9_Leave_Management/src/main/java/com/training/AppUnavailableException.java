package com.training;

class AppUnavailableException extends Exception {
    AppUnavailableException() {
        super("The leave app is not available right now. Please try again later.");
    }
}
