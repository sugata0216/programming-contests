package com.example.programmingcontests.exception;

// パスワード再設定の申請で、メールアドレスの入力が正しくない
public class InvalidPasswordResetRequestInputException extends RuntimeException {
    public InvalidPasswordResetRequestInputException(String message) {
        super(message);
    }
}
