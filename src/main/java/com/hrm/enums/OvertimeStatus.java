package com.hrm.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum OvertimeStatus {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    private final String code;

    @JsonValue
    public String getCode() { return code; }

    @JsonCreator
    public static OvertimeStatus fromCode(String code) {
        if (code == null) return null;
        for (OvertimeStatus v : values()) if (v.code.equals(code)) return v;
        return null;
    }

    @Converter(autoApply = false)
    public static class ConverterImpl implements AttributeConverter<OvertimeStatus, String> {
        public String convertToDatabaseColumn(OvertimeStatus a) { return a == null ? null : a.getCode(); }
        public OvertimeStatus convertToEntityAttribute(String db) { return fromCode(db); }
    }
}
