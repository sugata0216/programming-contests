package com.example.programmingcontests.exception;

// チェックリクエストの入力エラー
public class InvalidQuestionRequestInputException extends RuntimeException {
    public InvalidQuestionRequestInputException(String message) {
        super(message);
    }
}
