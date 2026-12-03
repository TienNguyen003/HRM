package com.hrm.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum HrRequestStatus {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    REJECTED("Rejected"),
    CLOSED("Closed");

    private final String code;

    @JsonValue
    public String getCode() { return code; }

    @JsonCreator
    public static HrRequestStatus fromCode(String code) {
        if (code == null) return null;
        for (HrRequestStatus v : values()) if (v.code.equals(code)) return v;
        return null;
    }

    @Converter(autoApply = false)
    public static class ConverterImpl implements AttributeConverter<HrRequestStatus, String> {
        public String convertToDatabaseColumn(HrRequestStatus a) { return a == null ? null : a.getCode(); }
        public HrRequestStatus convertToEntityAttribute(String db) { return fromCode(db); }
    }
}
