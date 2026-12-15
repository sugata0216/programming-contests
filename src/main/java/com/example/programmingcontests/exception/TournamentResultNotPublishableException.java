package com.example.programmingcontests.exception;

// 終了していない、公開済み、採点が残っているなどの理由で、大会の結果を公開できない
public class TournamentResultNotPublishableException extends RuntimeException {
    public TournamentResultNotPublishableException(String message) {
        super(message);
    }
}
