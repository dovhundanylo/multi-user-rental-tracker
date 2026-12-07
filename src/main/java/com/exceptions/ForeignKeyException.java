package com.exceptions;

public class ForeignKeyException extends RuntimeException {
    public ForeignKeyException(Throwable cause) {
        super("A write breaks a FOREIGN KEY rule", cause);
    }
}
