package com.example.programmingcontests.exception;

// 問題のチェックリクエストを送れない（権限がない、または承認済み）
public class QuestionRequestNotAllowedException extends RuntimeException {
    public QuestionRequestNotAllowedException(String message) {
        super(message);
    }
}
