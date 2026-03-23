package pt.ipleiria.estg.ei.dae.project.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum RoleEnum {
    COLABORADOR("colaborador"),
    RESPONSAVEL("responsavel"),
    ADMIN("admin");

    private final String value;

    RoleEnum(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static RoleEnum forValue(String value) {
        return fromValue(value);
    }

    @Override
    public String toString() {
        return value;
    }

    public static boolean isValidRole(String value) {
        for (RoleEnum r : RoleEnum.values()) {
            if (r.getValue().equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    public static RoleEnum fromValue(String value) {
        for (RoleEnum r : RoleEnum.values()) {
            if (r.getValue().equalsIgnoreCase(value)) return r;
        }
        throw new IllegalArgumentException("Invalid role value: " + value);
    }
}
