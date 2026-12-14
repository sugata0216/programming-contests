package com.example.programmingcontests.exception;

// 問題を編集できない（権限がない、または開催中・終了した大会で出題した）
public class QuestionEditNotAllowedException extends RuntimeException {
    public QuestionEditNotAllowedException(String message) {
        super(message);
    }
}
