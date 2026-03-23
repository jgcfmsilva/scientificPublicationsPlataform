package pt.ipleiria.estg.ei.dae.project.providers;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

public final class CorsConfig {

    private static final String DEFAULT_ORIGINS = "http://localhost:3000,http://127.0.0.1:3000";
    private static final boolean ALLOW_ALL = Boolean.parseBoolean(
            System.getenv().getOrDefault("CORS_ALLOW_ALL", "false")
    );
    private static final Set<String> ALLOWED_ORIGINS = loadAllowedOrigins();

    private CorsConfig() {}

    public static String resolveAllowedOrigin(String origin) {
        if (ALLOW_ALL) {
            return "*";
        }
        if (origin == null || origin.isBlank()) {
            return null;
        }
        if (ALLOWED_ORIGINS.isEmpty()) {
            return origin;
        }
        return ALLOWED_ORIGINS.contains(origin) ? origin : null;
    }

    public static String allowedMethods() {
        return "GET, POST, PUT, DELETE, OPTIONS, PATCH";
    }

    public static String allowedHeaders(String requestHeaders) {
        if (requestHeaders == null || requestHeaders.isBlank()) {
            return ALLOW_ALL ? "*" : "Content-Type, Authorization";
        }
        return requestHeaders;
    }

    public static boolean allowCredentials() {
        if (ALLOW_ALL) {
            return false;
        }
        return Boolean.parseBoolean(System.getenv().getOrDefault("CORS_ALLOW_CREDENTIALS", "true"));
    }

    private static Set<String> loadAllowedOrigins() {
        String raw = System.getenv("CORS_ALLOWED_ORIGINS");
        if (raw == null || raw.isBlank()) {
            raw = DEFAULT_ORIGINS;
        }
        Set<String> origins = Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toSet());
        return Collections.unmodifiableSet(origins);
    }
}
