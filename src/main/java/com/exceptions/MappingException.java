package com.exceptions;

public class MappingException extends RuntimeException {
    public MappingException(Throwable cause) {
        super("Row can't be mapped to object", cause);
    }
}
