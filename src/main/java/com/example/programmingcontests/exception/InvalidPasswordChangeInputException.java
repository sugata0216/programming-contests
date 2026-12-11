package com.example.programmingcontests.exception;

// パスワード変更の入力が空、形式が違う、確認用と違う、または現在のパスワードが違う
public class InvalidPasswordChangeInputException extends RuntimeException {
    public InvalidPasswordChangeInputException(String message) {
        super(message);
    }
}
