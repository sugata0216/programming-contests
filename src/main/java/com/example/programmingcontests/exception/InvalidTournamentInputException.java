package com.example.programmingcontests.exception;

// 大会の作成・編集の入力に誤りがある
public class InvalidTournamentInputException extends RuntimeException {
    public InvalidTournamentInputException(String message) {
        super(message);
    }
}
