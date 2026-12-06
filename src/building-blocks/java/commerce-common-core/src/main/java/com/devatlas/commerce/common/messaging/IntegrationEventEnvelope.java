package com.devatlas.commerce.common.messaging;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Canonical integration event envelope matching {@code docs/event-contracts/event-envelope.v1.schema.json}.
 */
public record IntegrationEventEnvelope<T>(
        UUID eventId,
        String eventType,
        int eventVersion,
        String source,
        String aggregateType,
        String aggregateId,
        long aggregateVersion,
        Instant occurredAt,
        String correlationId,
        String causationId,
        T payload) {

    public IntegrationEventEnvelope {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(eventType, "eventType must not be null");
        if (eventVersion < 1) {
            throw new IllegalArgumentException("eventVersion must be >= 1");
        }
        Objects.requireNonNull(source, "source must not be null");
        Objects.requireNonNull(aggregateType, "aggregateType must not be null");
        Objects.requireNonNull(aggregateId, "aggregateId must not be null");
        if (aggregateVersion < 1) {
            throw new IllegalArgumentException("aggregateVersion must be >= 1");
        }
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(correlationId, "correlationId must not be null");
        Objects.requireNonNull(payload, "payload must not be null");
    }
}
