package com.example.programmingcontests.exception;

public class InvalidSignupInputException extends RuntimeException {
    public InvalidSignupInputException(String message) {
        super(message);
    }
}
