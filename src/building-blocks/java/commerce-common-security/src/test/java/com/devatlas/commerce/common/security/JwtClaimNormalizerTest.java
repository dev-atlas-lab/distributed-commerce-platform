package com.devatlas.commerce.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.devatlas.commerce.common.error.ValidationException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JwtClaimNormalizerTest {

    @Test
    void shouldRejectSpaIdTokenAudience() {
        Map<String, Object> claims = Map.of("sub", "user-123", "aud", "commerce-web-spa");

        assertThatThrownBy(() -> JwtClaimNormalizer.normalize(claims))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("commerce-api");
    }

    @Test
    void shouldNormalizeKeycloakClaimsAndScopes() {
        Map<String, Object> claims = Map.of(
                "sub", "user-123",
                "aud", List.of("commerce-api"),
                "azp", "commerce-web-spa",
                "roles", List.of("CUSTOMER"),
                "realm_access", Map.of("roles", List.of("MERCHANT_ADMIN", "OPS_ADMIN")),
                "scope", "orders.read orders.write");

        AuthenticatedCaller caller = JwtClaimNormalizer.normalize(claims);

        assertThat(caller.subject()).isEqualTo("user-123");
        assertThat(caller.clientId()).isEqualTo("commerce-web-spa");
        assertThat(caller.roles()).containsExactlyInAnyOrder("CUSTOMER", "MERCHANT_ADMIN", "OPS_ADMIN");
        assertThat(caller.scopes()).containsExactlyInAnyOrder("orders.read", "orders.write");
    }
}
