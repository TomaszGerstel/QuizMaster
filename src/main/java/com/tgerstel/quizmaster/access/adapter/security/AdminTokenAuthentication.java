package com.tgerstel.quizmaster.access.adapter.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.util.List;

/**
 * A request that presented an Admin token. Presenting a token is enough to count as authenticated; whether it grants
 * access to the requested Quiz or Survey is decided per request by {@link AdminResourceAuthorizationManager}.
 * That split gives 401 for a missing token and 403 for a token of another resource.
 */
final class AdminTokenAuthentication extends AbstractAuthenticationToken {

    private final String token;

    AdminTokenAuthentication(String token) {
        super(List.of());
        this.token = token;
        setAuthenticated(true);
    }

    String token() {
        return token;
    }

    @Override
    public Object getCredentials() {
        return token;
    }

    @Override
    public Object getPrincipal() {
        return "author";
    }

    @Override
    public String toString() {
        return "AdminTokenAuthentication[token=***]";
    }
}
