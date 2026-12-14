package com.example.programmingcontests.exception;

// 問題の判断ができない（管理者でない、または結果を送信済み）
public class QuestionReviewNotAllowedException extends RuntimeException {
    public QuestionReviewNotAllowedException(String message) {
        super(message);
    }
}
