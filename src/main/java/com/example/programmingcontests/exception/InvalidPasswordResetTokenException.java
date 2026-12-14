package com.example.programmingcontests.exception;

// パスワード再設定の URL のトークンが、存在しないか期限切れ
public class InvalidPasswordResetTokenException extends RuntimeException {
    public InvalidPasswordResetTokenException(String message) {
        super(message);
    }
}
