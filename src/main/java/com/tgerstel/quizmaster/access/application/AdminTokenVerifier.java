package com.tgerstel.quizmaster.access.application;

import com.tgerstel.quizmaster.access.domain.AdminResource;

/**
 * Port that answers whether an Admin token grants Author access to one Quiz or Survey (ADR-0004, ticket 05).
 *
 * <p>Implemented by the module that owns the {@link #resource()}: it loads the aggregate and compares the token with
 * its stored {@code adminTokenHash} using {@code TokenHasher.matches}, which is constant-time. An unknown id must
 * answer {@code false} rather than throw, so the caller cannot tell a missing resource from a wrong token.
 */
public interface AdminTokenVerifier {

    AdminResource resource();

    boolean grantsAccess(String resourceId, String adminToken);
}
