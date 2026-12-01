package com.example.programmingcontests.exception;

// 自分自身のロールを変えようとした
public class SelfRoleChangeException extends RuntimeException {
    public SelfRoleChangeException(String message) {
        super(message);
    }
}
