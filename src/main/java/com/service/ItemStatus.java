package com.service;

import com.exceptions.BusinessRuleException;

import java.util.EnumSet;
import java.util.Set;

public enum ItemStatus {
    AVAILABLE("available"),
    RENTED("rented"),
    UNLISTED("unlisted");

    private final String dbValue;

    ItemStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static ItemStatus fromDb(String value) {
        for (ItemStatus status : values()) {
            if (status.dbValue.equals(value)) {
                return status;
            }
        }
        throw new BusinessRuleException("Unknown item status: " + value);
    }

    public Set<ItemStatus> allowedNext() {
        return switch (this) {
            case AVAILABLE -> EnumSet.of(RENTED, UNLISTED);
            case RENTED -> EnumSet.of(AVAILABLE, UNLISTED);
            case UNLISTED -> EnumSet.of(AVAILABLE);
        };
    }

    public boolean canMoveTo(ItemStatus next) {
        return allowedNext().contains(next);
    }

    public void requireMoveTo(ItemStatus next) {
        if (!canMoveTo(next)) {
            throw new BusinessRuleException("Invalid status change: " + dbValue + " -> " + next.dbValue);
        }
    }
}