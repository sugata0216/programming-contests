package com.example.programmingcontests.exception;

// パスワード再設定の画面で、新しいパスワードの入力が正しくない。
// 再設定の画面へ戻すために、URL のトークンを持たせる
public class InvalidPasswordResetInputException extends RuntimeException {
    private final String token;

    public InvalidPasswordResetInputException(String message, String token) {
        super(message);
        this.token = token;
    }

    public String getToken() {
        return token;
    }
}
