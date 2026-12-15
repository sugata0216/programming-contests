package com.example.programmingcontests.exception;

// 提出されたコードか言語に誤りがある
public class InvalidSubmissionInputException extends RuntimeException {
    public InvalidSubmissionInputException(String message) {
        super(message);
    }
}
