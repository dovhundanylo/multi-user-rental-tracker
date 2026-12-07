package com.exceptions;

public class DatabaseOpenException extends RuntimeException {
    public DatabaseOpenException(Throwable cause) {
        super("Database can't be opened", cause);
    }
}
