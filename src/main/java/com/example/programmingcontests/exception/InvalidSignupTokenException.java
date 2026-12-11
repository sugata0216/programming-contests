package com.example.programmingcontests.exception;

// 認証リンクが無効、期限切れ、または使用済み
public class InvalidSignupTokenException extends RuntimeException {
    public InvalidSignupTokenException(String message) {
        super(message);
    }
}
