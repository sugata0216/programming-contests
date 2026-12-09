package com.example.programmingcontests.exception;

// 開催前または開催中の大会で出題する問題を削除しようとした
public class QuestionInUpcomingTournamentException extends RuntimeException {
    public QuestionInUpcomingTournamentException(String message) {
        super(message);
    }
}
