package com.exceptions;

public class NotNullException extends RuntimeException {
    public NotNullException(Throwable cause) {
        super("A write breaks a NOT NULL rule", cause);
    }
}
