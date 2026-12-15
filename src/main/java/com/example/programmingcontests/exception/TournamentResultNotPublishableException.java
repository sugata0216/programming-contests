package com.example.programmingcontests.exception;

// 終了していない、公開済み、採点が残っているなどの理由で、大会の結果を公開できない。
// 大会履歴詳細へ戻すため、大会の URL を持つ
public class TournamentResultNotPublishableException extends RuntimeException {
    private final String tournamentUrl;

    public TournamentResultNotPublishableException(String message, String tournamentUrl) {
        super(message);
        this.tournamentUrl = tournamentUrl;
    }

    public String getTournamentUrl() {
        return tournamentUrl;
    }
}
