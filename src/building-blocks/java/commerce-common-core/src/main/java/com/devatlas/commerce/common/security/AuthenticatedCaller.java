package com.devatlas.commerce.common.security;

import java.util.Objects;
import java.util.Set;

/**
 * Normalized caller identity derived strictly from verified OAuth2/OIDC {@code access_token} claims (CH-05).
 */
public record AuthenticatedCaller(
        String subject,
        String clientId,
        Set<String> roles,
        Set<String> scopes,
        String audience) {

    public AuthenticatedCaller {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("subject must not be blank");
        }
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
        Objects.requireNonNull(audience, "audience must not be null");
    }
}
