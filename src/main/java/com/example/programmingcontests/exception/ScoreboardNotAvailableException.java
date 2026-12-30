package com.example.programmingcontests.exception;

// スコアボードを開けない。大会がないか、まだ始まっていない
public class ScoreboardNotAvailableException extends RuntimeException {
    public ScoreboardNotAvailableException(String message) {
        super(message);
    }
}
