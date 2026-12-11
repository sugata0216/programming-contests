package com.example.programmingcontests.exception;

// 問題を削除する権限がない
public class QuestionDeleteNotAllowedException extends RuntimeException {
    public QuestionDeleteNotAllowedException(String message) {
        super(message);
    }
}
