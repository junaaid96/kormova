package dev.kormova.security;

import dev.kormova.common.ApiException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Optional;

/** Reads the signed-in user's id from the JWT subject. */
public final class CurrentUser {
    private CurrentUser() {
    }

    public static Optional<Long> id(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwt) {
            return Optional.of(Long.valueOf(jwt.getToken().getSubject()));
        }
        return Optional.empty();
    }

    public static Long require(Authentication authentication) {
        return id(authentication).orElseThrow(() -> ApiException.unauthorized("Sign in required"));
    }

    public static boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}
