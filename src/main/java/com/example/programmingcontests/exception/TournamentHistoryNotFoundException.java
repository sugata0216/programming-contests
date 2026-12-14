package com.example.programmingcontests.exception;

// 大会履歴詳細で、url に当てはまる終了した公開済みの大会がない
public class TournamentHistoryNotFoundException extends RuntimeException {
    public TournamentHistoryNotFoundException(String message) {
        super(message);
    }
}
