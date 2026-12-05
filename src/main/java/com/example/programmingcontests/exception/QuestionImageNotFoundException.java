package com.example.programmingcontests.exception;

// 対象の問題の画像が見つからない
public class QuestionImageNotFoundException extends RuntimeException {
    public QuestionImageNotFoundException(String message) {
        super(message);
    }
}
