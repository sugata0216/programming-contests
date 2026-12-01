package com.example.programmingcontests.exception;

// ロールの値が空、または知らない値
public class InvalidRoleException extends RuntimeException {
    public InvalidRoleException(String message) {
        super(message);
    }
}
