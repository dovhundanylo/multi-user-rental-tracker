package com.exceptions;

public class UniqueException extends RuntimeException {
    public UniqueException(Throwable cause) {
        super("A write breaks a UNIQUE rule", cause);
    }
}
