package com.example.programmingcontests.exception;

// リクエスト、またはリクエストに含まれる問題が見つからない
public class RequestQuestionNotFoundException extends RuntimeException {
    public RequestQuestionNotFoundException(String message) {
        super(message);
    }
}
