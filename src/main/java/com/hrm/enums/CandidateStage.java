package com.hrm.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum CandidateStage {
    APPLIED("Applied"),
    SCREENING("Screening"),
    INTERVIEW("Interview"),
    OFFER("Offer"),
    HIRED("Hired"),
    REJECTED("Rejected");

    private final String code;

    @JsonValue
    public String getCode() { return code; }

    @JsonCreator
    public static CandidateStage fromCode(String code) {
        if (code == null) return null;
        for (CandidateStage v : values()) if (v.code.equals(code)) return v;
        return null;
    }

    @Converter(autoApply = false)
    public static class ConverterImpl implements AttributeConverter<CandidateStage, String> {
        public String convertToDatabaseColumn(CandidateStage a) { return a == null ? null : a.getCode(); }
        public CandidateStage convertToEntityAttribute(String db) { return fromCode(db); }
    }
}
