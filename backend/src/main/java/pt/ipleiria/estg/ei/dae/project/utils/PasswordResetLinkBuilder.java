package pt.ipleiria.estg.ei.dae.project.utils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class PasswordResetLinkBuilder {

    private PasswordResetLinkBuilder() {}

    public static String build(String token) {
        String baseUrl = System.getenv().getOrDefault("FRONTEND_BASE_URL", "http://localhost:3000");
        String path = System.getenv().getOrDefault("PASSWORD_RESET_PATH", "/reset-password");

        String normalizedBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        String encodedToken = URLEncoder.encode(token, StandardCharsets.UTF_8);

        return normalizedBase + normalizedPath + "?token=" + encodedToken;
    }
}
