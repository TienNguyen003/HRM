package com.hrm.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum PositionStatus {
    OPEN("Open"),
    CLOSED("Closed");

    private final String code;

    @JsonValue
    public String getCode() { return code; }

    @JsonCreator
    public static PositionStatus fromCode(String code) {
        if (code == null) return null;
        for (PositionStatus v : values()) if (v.code.equals(code)) return v;
        return null;
    }

    @Converter(autoApply = false)
    public static class ConverterImpl implements AttributeConverter<PositionStatus, String> {
        public String convertToDatabaseColumn(PositionStatus a) { return a == null ? null : a.getCode(); }
        public PositionStatus convertToEntityAttribute(String db) { return fromCode(db); }
    }
}
