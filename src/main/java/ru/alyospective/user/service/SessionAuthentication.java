package ru.alyospective.user.service;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

public final class SessionAuthentication {

    private SessionAuthentication() {}

    public static Authentication of(UserPrincipal principal) {
        if (!principal.enabled()) {
            throw new DisabledException("User is disabled");
        }
        var safePrincipal = new UserPrincipal(principal.userId(), null, principal.role(), true);
        return UsernamePasswordAuthenticationToken.authenticated(
                safePrincipal, null, safePrincipal.getAuthorities());
    }
}
