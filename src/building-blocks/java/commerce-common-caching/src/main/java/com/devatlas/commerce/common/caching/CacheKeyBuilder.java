package com.devatlas.commerce.common.caching;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Service-scoped Redis key builder and bounded TTL jitter helpers.
 */
public final class CacheKeyBuilder {

    private CacheKeyBuilder() {
    }

    public static String build(String servicePrefix, String entity, String identifier) {
        return normalize(servicePrefix) + ":" + normalize(entity) + ":" + normalize(identifier);
    }

    public static Duration applyJitter(Duration baseTtl, double jitterRatio) {
        return applyJitter(baseTtl, jitterRatio, ThreadLocalRandom.current().nextDouble());
    }

    public static Duration applyJitter(Duration baseTtl, double jitterRatio, double unitSample) {
        if (baseTtl == null || baseTtl.isNegative() || baseTtl.isZero()) {
            throw new IllegalArgumentException("baseTtl must be positive");
        }
        if (jitterRatio < 0.0d || jitterRatio >= 1.0d) {
            throw new IllegalArgumentException("jitterRatio must be in [0, 1)");
        }
        if (unitSample < 0.0d || unitSample > 1.0d) {
            throw new IllegalArgumentException("unitSample must be in [0, 1]");
        }
        if (jitterRatio == 0.0d) {
            return baseTtl;
        }
        double signedOffset = (unitSample * 2.0d - 1.0d) * jitterRatio;
        long millis = Math.max(1L, Math.round(baseTtl.toMillis() * (1.0d + signedOffset)));
        return Duration.ofMillis(millis);
    }

    private static String normalize(String segment) {
        if (segment == null || segment.isBlank()) {
            throw new IllegalArgumentException("Cache key segment must not be blank");
        }
        String trimmed = segment.trim();
        if (trimmed.contains(" ") || trimmed.contains(":")) {
            throw new IllegalArgumentException("Cache key segment must not contain whitespace or ':'");
        }
        return trimmed;
    }
}
