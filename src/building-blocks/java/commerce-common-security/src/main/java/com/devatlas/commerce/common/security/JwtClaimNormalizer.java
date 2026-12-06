package com.devatlas.commerce.common.security;

import com.devatlas.commerce.common.error.ErrorCode;
import com.devatlas.commerce.common.error.ValidationException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Implements the 5-step Keycloak-compatible claim normalization pipeline (CH-05, ADR-0006):
 * enforces {@code aud == "commerce-api"}, extracts {@code sub}, resolves {@code client_id}/{@code azp},
 * merges {@code roles} and {@code realm_access.roles}, and parses space-delimited {@code scope}.
 */
public final class JwtClaimNormalizer {

    private JwtClaimNormalizer() {
    }

    public static AuthenticatedCaller normalize(Map<String, Object> claims) {
        return normalize(claims, OidcSecurityProperties.DEFAULT_EXPECTED_AUDIENCE);
    }

    public static AuthenticatedCaller normalize(Map<String, Object> claims, String expectedAudience) {
        Objects.requireNonNull(claims, "claims must not be null");
        Objects.requireNonNull(expectedAudience, "expectedAudience must not be null");

        // Step 1: Reject id_token or tokens lacking expected API audience
        Set<String> audiences = extractStrings(claims.get("aud"));
        if (!audiences.contains(expectedAudience)) {
            throw new ValidationException(
                    ErrorCode.INVALID_ARGUMENT,
                    "Token audience does not include '" + expectedAudience + "'.");
        }

        // Step 2: Require non-blank subject
        Object subObj = claims.get("sub");
        String subject = subObj == null ? null : subObj.toString().trim();
        if (subject == null || subject.isEmpty()) {
            throw new ValidationException(
                    ErrorCode.INVALID_ARGUMENT,
                    "Verified access token is missing required 'sub' claim.");
        }

        // Step 3: Resolve client_id / azp
        String clientId = firstNonBlank(claims.get("client_id"), claims.get("azp"));

        // Step 4: Merge flat roles + realm_access.roles
        Set<String> roles = new HashSet<>(extractStrings(claims.get("roles")));
        Object realmAccess = claims.get("realm_access");
        if (realmAccess instanceof Map<?, ?> realmMap) {
            roles.addAll(extractStrings(realmMap.get("roles")));
        }

        // Step 5: Parse space-delimited OAuth2 scopes
        Set<String> scopes = new HashSet<>();
        Object scopeObj = claims.get("scope");
        if (scopeObj != null) {
            Arrays.stream(scopeObj.toString().split("\\s+"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(scopes::add);
        }

        return new AuthenticatedCaller(subject, clientId, roles, scopes, expectedAudience);
    }

    private static String firstNonBlank(Object primary, Object fallback) {
        if (primary != null && !primary.toString().isBlank()) {
            return primary.toString().trim();
        }
        if (fallback != null && !fallback.toString().isBlank()) {
            return fallback.toString().trim();
        }
        return null;
    }

    private static Set<String> extractStrings(Object value) {
        Set<String> result = new HashSet<>();
        if (value instanceof String str && !str.isBlank()) {
            result.add(str.trim());
        } else if (value instanceof Collection<?> col) {
            for (Object item : col) {
                if (item != null && !item.toString().isBlank()) {
                    result.add(item.toString().trim());
                }
            }
        }
        return result;
    }
}
