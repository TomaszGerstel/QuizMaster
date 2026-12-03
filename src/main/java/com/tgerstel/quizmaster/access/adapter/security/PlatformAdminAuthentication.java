package com.tgerstel.quizmaster.access.adapter.security;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

/** A request that presented the correct Platform Admin secret. */
final class PlatformAdminAuthentication extends AbstractAuthenticationToken {

    static final String ROLE = "PLATFORM_ADMIN";

    PlatformAdminAuthentication() {
        super(List.of(new SimpleGrantedAuthority("ROLE_" + ROLE)));
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public Object getPrincipal() {
        return "platform-admin";
    }
}
