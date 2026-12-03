package com.tgerstel.quizmaster.access.adapter.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * @param platformSecret secret of the Platform Admin ({@code PLATFORM_SECRET}); empty disables {@code /api/platform}
 * @param allowedOrigins frontend origins allowed by CORS ({@code CORS_ALLOWED_ORIGINS}, comma separated); empty
 *                       rejects every cross-origin request
 */
@ConfigurationProperties("quizmaster.security")
public record SecurityProperties(String platformSecret, List<String> allowedOrigins) {

    public SecurityProperties {
        allowedOrigins = allowedOrigins == null
                ? List.of()
                : allowedOrigins.stream().map(String::strip).filter(origin -> !origin.isEmpty()).toList();
    }
}
