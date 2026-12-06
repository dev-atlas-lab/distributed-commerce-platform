package com.devatlas.commerce.common.observability;

import java.util.Locale;
import java.util.Set;

/**
 * Shared OpenTelemetry constants and CH-07 zero-trust W3C baggage guard (ADR-0011).
 */
public final class TelemetryConstants {

    public static final Set<String> FORBIDDEN_AUTH_BAGGAGE_KEYS = Set.of(
            "sub",
            "user_id",
            "customer_id",
            "role",
            "roles",
            "scope",
            "scopes",
            "authorization",
            "fault.target");

    private TelemetryConstants() {
    }

    public static boolean isAllowedBaggageKey(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        return !FORBIDDEN_AUTH_BAGGAGE_KEYS.contains(key.trim().toLowerCase(Locale.ROOT));
    }
}
