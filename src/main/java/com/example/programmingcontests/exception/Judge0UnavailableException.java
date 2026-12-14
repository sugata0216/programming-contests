package com.example.programmingcontests.exception;

// Judge0 につながらないか、Judge0 がエラーを返した
public class Judge0UnavailableException extends RuntimeException {
    public Judge0UnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
