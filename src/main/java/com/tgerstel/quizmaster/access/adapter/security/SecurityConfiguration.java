package com.tgerstel.quizmaster.access.adapter.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tgerstel.quizmaster.access.application.AdminAccess;
import com.tgerstel.quizmaster.access.application.AdminTokenVerifier;
import com.tgerstel.quizmaster.access.domain.AdminResource;
import com.tgerstel.quizmaster.access.domain.PlatformSecret;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.Optional;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

/**
 * One stateless filter chain per actor (ADR-0004, ticket 05):
 * <ul>
 *     <li>{@code /api/platform/**}: Platform Admin, {@code X-Platform-Secret} equal to the configured secret;</li>
 *     <li>{@code /api/author/**}: Author, {@code X-Admin-Token} of the Quiz or Survey in the path. Creating content
 *     and resending Admin Links are open (rate-limited in ticket 06);</li>
 *     <li>everything else, including {@code /api/public/**}: open. Endpoints that need an attempt or response token
 *     read {@code X-Attempt-Token} themselves. The legacy {@code /api/quiz}, {@code /api/question} and
 *     {@code /api/submission} stay open until ticket 16 removes them.</li>
 * </ul>
 * No sessions and no CSRF protection: credentials travel in custom headers, never in cookies.
 */
@Slf4j
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfiguration {

    private static final String ID = "{" + AdminResourceAuthorizationManager.ID_VARIABLE + "}";
    private static final String QUIZ_PATH = "/api/author/quizzes/" + ID + "/**";
    private static final String SURVEY_PATH = "/api/author/surveys/" + ID + "/**";

    @Bean
    AdminAccess adminAccess(List<AdminTokenVerifier> verifiers) {
        return new AdminAccess(verifiers);
    }

    @Bean
    PlatformSecret platformSecret(SecurityProperties properties) {
        PlatformSecret secret = new PlatformSecret(properties.platformSecret());
        if (!secret.isConfigured()) {
            log.warn("No platform secret configured (PLATFORM_SECRET); /api/platform/** rejects every request");
        }
        return secret;
    }

    @Bean
    ProblemDetailsSecurityHandler problemDetailsSecurityHandler(ObjectMapper objectMapper) {
        return new ProblemDetailsSecurityHandler(objectMapper);
    }

    @Bean
    @Order(1)
    SecurityFilterChain platformFilterChain(HttpSecurity http, PlatformSecret platformSecret,
                                            ProblemDetailsSecurityHandler problems) throws Exception {
        HeaderAuthenticationFilter platformFilter = new HeaderAuthenticationFilter(ActorHeaders.PLATFORM_SECRET,
                secret -> platformSecret.matches(secret)
                        ? Optional.<Authentication>of(new PlatformAdminAuthentication())
                        : Optional.empty());
        return stateless(http, problems)
                .securityMatcher("/api/platform/**")
                .addFilterBefore(platformFilter, AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(requests -> requests.anyRequest().hasRole(PlatformAdminAuthentication.ROLE))
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain authorFilterChain(HttpSecurity http, AdminAccess adminAccess,
                                          ProblemDetailsSecurityHandler problems) throws Exception {
        HeaderAuthenticationFilter adminFilter = new HeaderAuthenticationFilter(ActorHeaders.ADMIN_TOKEN,
                token -> Optional.of(new AdminTokenAuthentication(token)));
        return stateless(http, problems)
                .securityMatcher("/api/author/**")
                .addFilterBefore(adminFilter, AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(
                                antMatcher(HttpMethod.POST, "/api/author/quizzes"),
                                antMatcher(HttpMethod.POST, "/api/author/surveys"),
                                antMatcher(HttpMethod.POST, "/api/author/admin-link/resend")).permitAll()
                        .requestMatchers(antMatcher(QUIZ_PATH))
                        .access(new AdminResourceAuthorizationManager(AdminResource.QUIZ, adminAccess))
                        .requestMatchers(antMatcher(SURVEY_PATH))
                        .access(new AdminResourceAuthorizationManager(AdminResource.SURVEY, adminAccess))
                        .anyRequest().denyAll())
                .build();
    }

    @Bean
    @Order(3)
    SecurityFilterChain openFilterChain(HttpSecurity http, ProblemDetailsSecurityHandler problems) throws Exception {
        return stateless(http, problems)
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .build();
    }

    /** Used by {@code http.cors()} in every chain, which finds it by this bean name. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.allowedOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type", "Accept", "X-Correlation-Id",
                ActorHeaders.ADMIN_TOKEN, ActorHeaders.ATTEMPT_TOKEN, ActorHeaders.PLATFORM_SECRET));
        cors.setExposedHeaders(List.of("X-Correlation-Id", "Location", "Retry-After"));
        cors.setAllowCredentials(false);
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    private static HttpSecurity stateless(HttpSecurity http, ProblemDetailsSecurityHandler problems) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problems)
                        .accessDeniedHandler(problems));
    }
}
