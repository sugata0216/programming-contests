package com.example.programmingcontests.exception;

// 対象のユーザーが見つからない
public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String message) {
        super(message);
    }
}
