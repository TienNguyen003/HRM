package com.hrm.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum AttendanceStatus {
    PRESENT("Present"),
    LATE("Late"),
    ABSENT("Absent"),
    ON_LEAVE("On Leave"),
    WORKING_FROM_HOME("Working From Home");

    private final String code;

    @JsonValue
    public String getCode() { return code; }

    @JsonCreator
    public static AttendanceStatus fromCode(String code) {
        if (code == null) return null;
        for (AttendanceStatus v : values()) if (v.code.equals(code)) return v;
        return null;
    }

    @Converter(autoApply = false)
    public static class ConverterImpl implements AttributeConverter<AttendanceStatus, String> {
        public String convertToDatabaseColumn(AttendanceStatus a) { return a == null ? null : a.getCode(); }
        public AttendanceStatus convertToEntityAttribute(String db) { return fromCode(db); }
    }
}
