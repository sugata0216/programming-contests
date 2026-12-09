package com.example.programmingcontests.exception;

// 対象の問題が見つからない
public class QuestionNotFoundException extends RuntimeException {
    public QuestionNotFoundException(String message) {
        super(message);
    }
}
