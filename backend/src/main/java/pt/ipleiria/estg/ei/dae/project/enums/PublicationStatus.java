package pt.ipleiria.estg.ei.dae.project.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum PublicationStatus {
    DRAFT("draft"),
    PENDING_AUTHOR("pending_author"),
    ARCHIVED("archived"),
    PENDING_APPROVAL("pending_approval"),
    ACTIVE("active"),
    REJECTED("rejected");

    private final String value;

    PublicationStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }

    public static PublicationStatus fromValue(String value) {
        for (PublicationStatus s : PublicationStatus.values()) {
            if (s.getValue().equalsIgnoreCase(value)) return s;
        }
        throw new IllegalArgumentException("Invalid publication status: " + value);
    }
}
