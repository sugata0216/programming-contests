package com.example.programmingcontests.exception;

// 問題の判断の入力が正しくない
public class InvalidQuestionReviewInputException extends RuntimeException {
    public InvalidQuestionReviewInputException(String message) {
        super(message);
    }
}
