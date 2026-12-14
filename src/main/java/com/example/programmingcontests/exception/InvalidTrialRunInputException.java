package com.example.programmingcontests.exception;

// 試し実行の入力（言語、コード、テストケース、トークン）に誤りがある
public class InvalidTrialRunInputException extends RuntimeException {
    public InvalidTrialRunInputException(String message) {
        super(message);
    }
}
