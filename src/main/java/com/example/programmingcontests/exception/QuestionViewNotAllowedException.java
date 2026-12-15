package com.example.programmingcontests.exception;

// 問題を見る権限がない（ほかの人が作った、承認済みでない問題）
public class QuestionViewNotAllowedException extends RuntimeException {
    public QuestionViewNotAllowedException(String message) {
        super(message);
    }
}
