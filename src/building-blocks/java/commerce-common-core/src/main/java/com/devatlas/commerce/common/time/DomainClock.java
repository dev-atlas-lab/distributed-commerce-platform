package com.devatlas.commerce.common.time;

import java.time.Instant;

/**
 * Pure clock abstraction for deterministic domain and application unit testing.
 */
@FunctionalInterface
public interface DomainClock {

    Instant utcNow();

    static DomainClock systemUtc() {
        return Instant::now;
    }
}
