package pt.ipleiria.estg.ei.dae.project.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum ProcessStatus {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected"),
    CORRECTED("corrected");

    private final String value;

    ProcessStatus(String value) {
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

    public static boolean isValid(ProcessStatus status) {
        for (ProcessStatus s : ProcessStatus.values()) {
            if (s == status) return true;
        }
        return false;
    }

    public static ProcessStatus fromValue(String value) {
        for (ProcessStatus s : ProcessStatus.values()) {
            if (s.getValue().equalsIgnoreCase(value)) return s;
        }
        throw new IllegalArgumentException("Invalid process status: " + value);
    }
}
