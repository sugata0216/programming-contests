package com.example.programmingcontests.exception;

// 問題の登録の入力に誤りがある
public class InvalidQuestionInputException extends RuntimeException {
    public InvalidQuestionInputException(String message) {
        super(message);
    }
}
