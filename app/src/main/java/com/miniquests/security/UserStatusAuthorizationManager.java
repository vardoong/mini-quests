package com.miniquests.security;

import com.miniquests.error.UserSuspendedException;
import com.miniquests.user.application.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class UserStatusAuthorizationManager
        implements AuthorizationManager<RequestAuthorizationContext> {

    private final UserService userService;

    @Override
    public AuthorizationResult authorize(
            Supplier<? extends Authentication> authentication,
            RequestAuthorizationContext context
    ) {
        Authentication currentAuthentication = authentication.get();

        if (currentAuthentication == null
                || !(currentAuthentication.getPrincipal() instanceof Jwt jwt)) {
            return new AuthorizationDecision(false);
        }

        URL issuer = jwt.getIssuer();
        String subject = jwt.getSubject();

        if (issuer == null || subject == null || subject.isBlank()) {
            throw new MissingRequiredClaimsAuthenticationException();
        }

        boolean suspended = userService.isSuspendedUser(issuer.toString(), subject);
        if (suspended) {
            throw new UserSuspendedException();
        }
        return new AuthorizationDecision(true);
    }
}
