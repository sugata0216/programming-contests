package com.example.programmingcontests.exception;

// 大会が見つからない（存在しない、または削除済み）
public class TournamentNotFoundException extends RuntimeException {
    public TournamentNotFoundException(String message) {
        super(message);
    }
}
