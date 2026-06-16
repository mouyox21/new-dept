package com.debtcollector.bff.shared.exception;

public class ScoringServiceException extends RuntimeException {
    public ScoringServiceException(String message) {
        super(message);
    }

    public ScoringServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
