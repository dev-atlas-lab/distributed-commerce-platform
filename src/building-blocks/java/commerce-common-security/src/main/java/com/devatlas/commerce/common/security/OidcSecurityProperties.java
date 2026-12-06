package com.devatlas.commerce.common.security;

import java.util.Set;

/**
 * Configuration properties for OIDC / RFC 9068 OAuth2 resource server validation (ADR-0006, CH-05).
 */
public class OidcSecurityProperties {

    public static final String DEFAULT_EXPECTED_AUDIENCE = "commerce-api";

    private String authority = "";
    private String jwksUri = "";
    private String expectedAudience = DEFAULT_EXPECTED_AUDIENCE;
    private Set<String> allowedAuthorizedParties = Set.of("commerce-web-spa", "commerce-ai-worker");

    public String getAuthority() {
        return authority;
    }

    public void setAuthority(String authority) {
        this.authority = authority;
    }

    public String getJwksUri() {
        return jwksUri;
    }

    public void setJwksUri(String jwksUri) {
        this.jwksUri = jwksUri;
    }

    public String getExpectedAudience() {
        return expectedAudience;
    }

    public void setExpectedAudience(String expectedAudience) {
        this.expectedAudience = expectedAudience;
    }

    public Set<String> getAllowedAuthorizedParties() {
        return allowedAuthorizedParties;
    }

    public void setAllowedAuthorizedParties(Set<String> allowedAuthorizedParties) {
        this.allowedAuthorizedParties = allowedAuthorizedParties == null ? Set.of() : Set.copyOf(allowedAuthorizedParties);
    }
}
