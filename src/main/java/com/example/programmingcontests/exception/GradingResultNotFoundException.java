package com.example.programmingcontests.exception;

// 大会か問題がない、または自分がその問題に提出していない
public class GradingResultNotFoundException extends RuntimeException {
    public GradingResultNotFoundException(String message) {
        super(message);
    }
}
