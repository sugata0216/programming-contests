package com.example.programmingcontests.exception;

// 大会の通知メールの認証 URL のトークンが、存在しないか、大会が始まって使えなくなった
public class InvalidEmailVerificationTokenException extends RuntimeException {
    public InvalidEmailVerificationTokenException(String message) {
        super(message);
    }
}
