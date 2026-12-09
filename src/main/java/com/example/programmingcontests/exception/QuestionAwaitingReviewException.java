package com.example.programmingcontests.exception;

// 承認待ちの問題は削除できない
public class QuestionAwaitingReviewException extends RuntimeException {
    public QuestionAwaitingReviewException(String message) {
        super(message);
    }
}
