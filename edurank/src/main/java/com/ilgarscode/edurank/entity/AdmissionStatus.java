package com.ilgarscode.edurank.entity;

import java.util.Arrays;
import java.util.Optional;

/**
 * Admission status of a student. The Azerbaijani label is what is stored
 * in the database (compatible with data created by earlier versions)
 * and what the API returns.
 */
public enum AdmissionStatus {

    PENDING("Gözləyir"),
    AWAITING_APPROVAL("Təsdiq gözləyir"),
    ADMITTED("Qəbul oldu"),
    REJECTED("Rədd edildi");

    private final String label;

    AdmissionStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static Optional<AdmissionStatus> fromLabel(String label) {
        return Arrays.stream(values())
                .filter(status -> status.label.equals(label))
                .findFirst();
    }
}
