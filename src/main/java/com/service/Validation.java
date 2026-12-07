package com.service;

import com.exceptions.BusinessRuleException;

final class Validation {
    private Validation() {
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