package com.example.programmingcontests.exception;

// 結果を送信しようとしたが、まだ判断していない問題が残っている
public class UnreviewedQuestionRemainingException extends RuntimeException {
    public UnreviewedQuestionRemainingException(String message) {
        super(message);
    }
}
