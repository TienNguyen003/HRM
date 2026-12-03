package com.hrm.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum PayrollStatus {
    DRAFT("Draft"),
    APPROVED("Approved"),
    PAID("Paid"),
    CANCELLED("Cancelled");

    private final String code;

    @JsonValue
    public String getCode() { return code; }

    @JsonCreator
    public static PayrollStatus fromCode(String code) {
        if (code == null) return null;
        for (PayrollStatus v : values()) if (v.code.equals(code)) return v;
        return null;
    }

    @Converter(autoApply = false)
    public static class ConverterImpl implements AttributeConverter<PayrollStatus, String> {
        public String convertToDatabaseColumn(PayrollStatus a) { return a == null ? null : a.getCode(); }
        public PayrollStatus convertToEntityAttribute(String db) { return fromCode(db); }
    }
}
