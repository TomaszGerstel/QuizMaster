package com.tgerstel.quizmaster.configuration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Masks secrets before request data is logged. Tokens of Admin Links, Result Links and attempts must never reach
 * the logs (ADR-0004), whatever field, parameter or header they travel in.
 *
 * <p>A name is sensitive when, ignoring case, it contains {@code token}, {@code secret} or {@code password},
 * or equals {@code pass}, {@code pwd}, {@code authorization} or {@code cookie}. So {@code attemptToken},
 * {@code X-Admin-Token} and {@code X-Platform-Secret} are masked, while {@code passThreshold} is not.
 */
public final class LogSanitizer {

    public static final String MASK = "***";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Set<String> SENSITIVE_FRAGMENTS = Set.of("token", "secret", "password");
    private static final Set<String> SENSITIVE_EXACT = Set.of("pass", "pwd", "authorization", "cookie");

    private static final String SENSITIVE_NAME = "[\\w.-]*(?:token|secret|password)[\\w.-]*|pass|pwd";
    private static final Pattern KEY_VALUE = Pattern.compile(
            "(?i)(?<![\\w.-])(" + SENSITIVE_NAME + ")=([^&\\s]+)");
    private static final Pattern JSON_LIKE = Pattern.compile(
            "(?i)\"(" + SENSITIVE_NAME + ")\"\\s*:\\s*\".*?\"");

    private LogSanitizer() {}

    /** Masks sensitive fields of a JSON body; falls back to key=value and "key":"value" patterns for other text. */
    public static String sanitize(String body) {
        if (body == null || body.isBlank()) {
            return body;
        }

        try {
            JsonNode root = MAPPER.readTree(body);
            maskNode(root);
            return MAPPER.writeValueAsString(root);
        } catch (Exception e) {
            return maskByRegex(body);
        }
    }

    /** Masks sensitive parameters of a query string, e.g. {@code token=abc&page=2} → {@code token=***&page=2}. */
    public static String sanitizeQuery(String query) {
        return query == null || query.isBlank() ? query : maskByRegex(query);
    }

    /** Whether a header (or any name) carries a secret. */
    public static boolean isSensitive(String name) {
        if (name == null) {
            return false;
        }
        var normalized = name.toLowerCase(Locale.ROOT);
        return SENSITIVE_EXACT.contains(normalized) || SENSITIVE_FRAGMENTS.stream().anyMatch(normalized::contains);
    }

    /** The value to log for a header: masked when the header is sensitive. */
    public static String headerValue(String name, String value) {
        return isSensitive(name) && value != null ? MASK : value;
    }

    private static void maskNode(JsonNode node) {
        if (node.isObject()) {
            ObjectNode obj = (ObjectNode) node;
            Iterator<String> fields = obj.fieldNames();

            while (fields.hasNext()) {
                String field = fields.next();
                JsonNode child = obj.get(field);

                if (isSensitive(field)) {
                    obj.put(field, MASK);
                } else {
                    maskNode(child);
                }
            }
        } else if (node.isArray()) {
            node.forEach(LogSanitizer::maskNode);
        }
    }

    private static String maskByRegex(String input) {
        var masked = KEY_VALUE.matcher(input).replaceAll("$1=" + MASK);
        return JSON_LIKE.matcher(masked).replaceAll("\"$1\":\"" + MASK + "\"");
    }
}
