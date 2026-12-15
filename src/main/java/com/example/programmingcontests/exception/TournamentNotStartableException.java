package com.example.programmingcontests.exception;

// 公開済みで開催前の大会でないか、開始日時より前なので、大会を開始できない
public class TournamentNotStartableException extends RuntimeException {
    public TournamentNotStartableException(String message) {
        super(message);
    }
}
