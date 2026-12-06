package com.devatlas.commerce.common.idempotency;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Pure port for reading and coordinating fenced {@code idempotency_records} (CH-03).
 */
public interface IdempotencyStore {

    record IdempotencyRecord(
            UUID scopeOwnerId,
            String endpointId,
            String idempotencyKey,
            String payloadHash,
            IdempotencyStatus status,
            long leaseGeneration,
            UUID downstreamOperationId,
            Integer httpStatusCode,
            String responsePayloadJson,
            Instant leaseExpiresAt) {
    }

    Optional<IdempotencyRecord> find(UUID scopeOwnerId, String endpointId, String idempotencyKey);
}
