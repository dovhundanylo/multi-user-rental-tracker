package com.service;

public enum RentalStatus {
    ACTIVE("active"),
    CLOSED("closed");

    private final String dbValue;

    RentalStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }
}