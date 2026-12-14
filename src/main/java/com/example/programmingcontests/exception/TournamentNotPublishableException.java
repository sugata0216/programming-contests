package com.example.programmingcontests.exception;

// 下書きでないか、公開の条件（開始日時、出題する問題）を満たさないので、大会を公開できない
public class TournamentNotPublishableException extends RuntimeException {
    public TournamentNotPublishableException(String message) {
        super(message);
    }
}
