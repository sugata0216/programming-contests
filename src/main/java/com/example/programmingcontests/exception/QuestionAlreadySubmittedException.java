package com.example.programmingcontests.exception;

// すでに提出した問題に、もう一度提出しようとした
public class QuestionAlreadySubmittedException extends RuntimeException {
    public QuestionAlreadySubmittedException(String message) {
        super(message);
    }
}
