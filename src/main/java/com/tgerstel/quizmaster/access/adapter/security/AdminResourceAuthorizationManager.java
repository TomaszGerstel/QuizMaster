package com.tgerstel.quizmaster.access.adapter.security;

import com.tgerstel.quizmaster.access.application.AdminAccess;
import com.tgerstel.quizmaster.access.domain.AdminResource;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.util.function.Supplier;

/**
 * Grants a request when its Admin token belongs to the Quiz or Survey whose id is the {@code {id}} path variable.
 */
final class AdminResourceAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    static final String ID_VARIABLE = "id";

    private final AdminResource resource;
    private final AdminAccess adminAccess;

    AdminResourceAuthorizationManager(AdminResource resource, AdminAccess adminAccess) {
        this.resource = resource;
        this.adminAccess = adminAccess;
    }

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, RequestAuthorizationContext context) {
        if (!(authentication.get() instanceof AdminTokenAuthentication admin)) {
            return new AuthorizationDecision(false);
        }
        String resourceId = context.getVariables().get(ID_VARIABLE);
        return new AuthorizationDecision(adminAccess.isGranted(resource, resourceId, admin.token()));
    }
}
