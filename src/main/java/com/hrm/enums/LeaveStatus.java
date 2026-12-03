package com.hrm.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

public enum LeaveStatus {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled");

    private final String code;

    LeaveStatus(String code) { this.code = code; }

    @com.fasterxml.jackson.annotation.JsonValue
    public String getCode() { return code; }

    @com.fasterxml.jackson.annotation.JsonCreator
    public static LeaveStatus fromCode(String code) {
        if (code == null) return null;
        for (LeaveStatus v : values()) if (v.code.equals(code)) return v;
        return null;
    }

    @Converter(autoApply = false)
    public static class ConverterImpl implements AttributeConverter<LeaveStatus, String> {
        @Override
        public String convertToDatabaseColumn(LeaveStatus attribute) {
            return attribute == null ? null : attribute.getCode();
        }

        @Override
        public LeaveStatus convertToEntityAttribute(String dbData) {
            if (dbData == null) return null;
            for (LeaveStatus v : values()) if (v.getCode().equals(dbData)) return v;
            return null;
        }
    }
}
