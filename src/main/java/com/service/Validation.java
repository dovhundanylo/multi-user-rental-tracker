package com.service;

import java.nio.charset.StandardCharsets;

import com.exceptions.BusinessRuleException;

final class Validation {
    private Validation() {
    }

    static void requirePassword(String value) {
        if (value == null || value.isBlank()) {
            throw new BusinessRuleException("Password must not be empty");
        }

        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);

        if (bytes.length > 72) {
            throw new BusinessRuleException("Password must not exceed 72 bytes");
        }
    }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BusinessRuleException(field + " must not be empty");
        }
        return value.trim();
    }

    static void requirePositive(int value, String field) {
        if (value <= 0) {
            throw new BusinessRuleException(field + " must be greater than 0");
        }
    }
}