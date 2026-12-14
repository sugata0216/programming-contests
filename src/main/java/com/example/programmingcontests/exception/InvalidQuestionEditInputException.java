package com.example.programmingcontests.exception;

// 問題の編集の入力に誤りがある。編集の画面へ戻すため、問題の id を持つ
public class InvalidQuestionEditInputException extends RuntimeException {
    private final int questionId;

    public InvalidQuestionEditInputException(int questionId, String message) {
        super(message);
        this.questionId = questionId;
    }

    public int getQuestionId() {
        return questionId;
    }
}
