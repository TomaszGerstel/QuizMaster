package com.tgerstel.quizmaster.access.adapter.security;

/**
 * Request headers that carry the tokens. The frontend reads tokens from the URL fragment and sends them here, so they
 * never appear in URLs, server logs or {@code Referer} headers (ADR-0004).
 */
public final class ActorHeaders {

    /** Admin Link token; required on {@code /api/author/**} except creation and resend. */
    public static final String ADMIN_TOKEN = "X-Admin-Token";

    /** One-time attempt or response token; read by the {@code /api/public/**} endpoints that need it. */
    public static final String ATTEMPT_TOKEN = "X-Attempt-Token";

    /** Configured Platform Admin secret; required on {@code /api/platform/**}. */
    public static final String PLATFORM_SECRET = "X-Platform-Secret";

    private ActorHeaders() {
    }
}
