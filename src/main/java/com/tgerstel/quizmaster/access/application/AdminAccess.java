package com.tgerstel.quizmaster.access.application;

import com.tgerstel.quizmaster.access.domain.AdminResource;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/**
 * Decides Author access by delegating to the {@link AdminTokenVerifier} of the requested resource.
 * A resource without a registered verifier grants nothing.
 */
public class AdminAccess {

    private final Map<AdminResource, AdminTokenVerifier> verifiers = new EnumMap<>(AdminResource.class);

    public AdminAccess(Collection<AdminTokenVerifier> verifiers) {
        for (AdminTokenVerifier verifier : verifiers) {
            AdminTokenVerifier previous = this.verifiers.put(verifier.resource(), verifier);
            if (previous != null) {
                throw new IllegalStateException("Two AdminTokenVerifiers for " + verifier.resource() + ": "
                        + previous.getClass().getName() + " and " + verifier.getClass().getName());
            }
        }
    }

    public boolean isGranted(AdminResource resource, String resourceId, String adminToken) {
        if (resourceId == null || resourceId.isBlank() || adminToken == null || adminToken.isEmpty()) {
            return false;
        }
        AdminTokenVerifier verifier = verifiers.get(resource);
        return verifier != null && verifier.grantsAccess(resourceId, adminToken);
    }
}
