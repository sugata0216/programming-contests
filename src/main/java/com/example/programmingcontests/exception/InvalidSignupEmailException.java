package com.example.programmingcontests.exception;

// 新規登録で入力されたメールアドレスが空、長すぎる、または形式不正
public class InvalidSignupEmailException extends RuntimeException {
    public InvalidSignupEmailException(String message) {
        super(message);
    }
}
