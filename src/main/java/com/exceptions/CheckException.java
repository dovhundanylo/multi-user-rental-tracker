package com.exceptions;

public class CheckException extends RuntimeException {
    public CheckException(Throwable cause) {
        super("A write breaks a CHECK rule", cause);
    }
}
