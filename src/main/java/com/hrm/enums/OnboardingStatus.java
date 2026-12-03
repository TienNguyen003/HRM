package com.hrm.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum OnboardingStatus {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String code;

    @JsonValue
    public String getCode() { return code; }

    @JsonCreator
    public static OnboardingStatus fromCode(String code) {
        if (code == null) return null;
        for (OnboardingStatus v : values()) if (v.code.equals(code)) return v;
        return null;
    }

    @Converter(autoApply = false)
    public static class ConverterImpl implements AttributeConverter<OnboardingStatus, String> {
        public String convertToDatabaseColumn(OnboardingStatus a) { return a == null ? null : a.getCode(); }
        public OnboardingStatus convertToEntityAttribute(String db) { return fromCode(db); }
    }
}
