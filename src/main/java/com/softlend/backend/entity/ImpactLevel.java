package com.softlend.backend.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum ImpactLevel {
    HIGH("high"),
    MEDIUM("medium"),
    LOW("low");

    private final String value;

    ImpactLevel(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ImpactLevel fromValue(String value) {
        for (ImpactLevel level : values()) {
            if (level.value.equalsIgnoreCase(value)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Invalid impact value: " + value
                + " (expected one of: high, medium, low)");
    }

    @jakarta.persistence.Converter(autoApply = true)
    public static class Converter implements AttributeConverter<ImpactLevel, String> {
        @Override
        public String convertToDatabaseColumn(ImpactLevel attribute) {
            return attribute == null ? null : attribute.getValue();
        }

        @Override
        public ImpactLevel convertToEntityAttribute(String dbData) {
            return dbData == null ? null : ImpactLevel.fromValue(dbData);
        }
    }
}
