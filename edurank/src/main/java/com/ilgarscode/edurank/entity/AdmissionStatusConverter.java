package com.ilgarscode.edurank.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class AdmissionStatusConverter
        implements AttributeConverter<AdmissionStatus, String> {

    @Override
    public String convertToDatabaseColumn(AdmissionStatus status) {
        return status == null ? null : status.getLabel();
    }

    @Override
    public AdmissionStatus convertToEntityAttribute(String label) {
        // Unknown legacy values (e.g. "ACTIVE" stored for admins) map to null.
        return label == null
                ? null
                : AdmissionStatus.fromLabel(label).orElse(null);
    }
}
