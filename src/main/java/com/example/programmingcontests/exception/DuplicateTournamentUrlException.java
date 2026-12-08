package com.example.programmingcontests.exception;

// 大会の URL が、すでにほかの大会で使われている
public class DuplicateTournamentUrlException extends RuntimeException {
    public DuplicateTournamentUrlException(String message) {
        super(message);
    }
}
