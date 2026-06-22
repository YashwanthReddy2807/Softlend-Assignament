package com.softlend.backend.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;


public enum OfferStatus {
    PENDING("pending"),
    ACTIVE("active"),
    DISBURSED("disbursed");

    private final String value;

    OfferStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static OfferStatus fromValue(String value) {
        for (OfferStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid offer status: " + value
                + " (expected one of: pending, active, disbursed)");
    }

    /**
     * Enforces the strictly sequential transition rule:
     * pending -> active -> disbursed only. No skipping, no going backwards.
     */
    public boolean canTransitionTo(OfferStatus next) {
        return (this == PENDING && next == ACTIVE) || (this == ACTIVE && next == DISBURSED);
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class Converter implements AttributeConverter<OfferStatus, String> {
        @Override
        public String convertToDatabaseColumn(OfferStatus attribute) {
            return attribute == null ? null : attribute.getValue();
        }

        @Override
        public OfferStatus convertToEntityAttribute(String dbData) {
            return dbData == null ? null : OfferStatus.fromValue(dbData);
        }
    }
}
