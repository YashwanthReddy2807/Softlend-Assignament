package com.softlend.backend.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum GapStatus {
    OPEN("open"),
    RESOLVED("resolved");

    private final String value;

    GapStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static GapStatus fromValue(String value) {
        for (GapStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Invalid gap status: " + value);
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class Converter implements AttributeConverter<GapStatus, String> {
        @Override
        public String convertToDatabaseColumn(GapStatus attribute) {
            return attribute == null ? null : attribute.getValue();
        }

        @Override
        public GapStatus convertToEntityAttribute(String dbData) {
            return dbData == null ? null : GapStatus.fromValue(dbData);
        }
    }
}
