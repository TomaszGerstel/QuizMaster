package com.tgerstel.quizmaster.access.adapter.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.function.Function;

/**
 * Turns a token header into an {@link Authentication}. Without the header, or when {@code authenticator} rejects it,
 * the request continues as anonymous and the authorisation rules answer 401.
 *
 * <p>Not a Spring bean on purpose: Spring Boot would otherwise also register it as a servlet filter for every path.
 */
final class HeaderAuthenticationFilter extends OncePerRequestFilter {

    private final String header;
    private final Function<String, Optional<Authentication>> authenticator;
    private final SecurityContextHolderStrategy contextHolder = SecurityContextHolder.getContextHolderStrategy();

    HeaderAuthenticationFilter(String header, Function<String, Optional<Authentication>> authenticator) {
        this.header = header;
        this.authenticator = authenticator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String value = request.getHeader(header);
        if (value != null && !value.isEmpty()) {
            authenticator.apply(value).ifPresent(authentication -> {
                SecurityContext context = contextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                contextHolder.setContext(context);
            });
        }
        chain.doFilter(request, response);
    }
}
