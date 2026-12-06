package com.devatlas.commerce.common.messaging;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;

/**
 * Canonical Kafka &amp; Outbox conventions enforcing CH-04 generation-scoped transactional IDs
 * and non-blocking retry/DLQ topic taxonomy (ADR-0003, ADR-0010).
 */
public final class KafkaConventions {

    public enum InboxOutcome {
        APPLIED,
        IGNORED_STALE
    }

    public enum DeferredEventStatus {
        DEFERRED,
        APPLIED,
        EXPIRED_QUARANTINED
    }

    public record OutboxRelayShardLease(
            int shardId,
            String ownerId,
            long leaseEpoch,
            Instant leaseExpiresAt) {
    }

    private KafkaConventions() {
    }

    public static String buildTransactionalId(String serviceName, int shardId, long generation) {
        if (serviceName == null || serviceName.isBlank()) {
            throw new IllegalArgumentException("serviceName must not be blank");
        }
        if (shardId < 0) {
            throw new IllegalArgumentException("shardId must be >= 0");
        }
        if (generation < 1) {
            throw new IllegalArgumentException("generation must be >= 1");
        }
        return serviceName.trim() + "-outbox-shard-" + shardId + "-gen-" + generation;
    }

    public static String buildRetryTopic(String baseTopic, String consumerGroup) {
        if (baseTopic == null || baseTopic.isBlank() || consumerGroup == null || consumerGroup.isBlank()) {
            throw new IllegalArgumentException("baseTopic and consumerGroup must not be blank");
        }
        return baseTopic.trim() + "." + consumerGroup.trim() + ".retry.1m";
    }

    public static String buildDlqTopic(String baseTopic, String consumerGroup) {
        if (baseTopic == null || baseTopic.isBlank() || consumerGroup == null || consumerGroup.isBlank()) {
            throw new IllegalArgumentException("baseTopic and consumerGroup must not be blank");
        }
        return baseTopic.trim() + "." + consumerGroup.trim() + ".dlq.v1";
    }

    public static int computeShardId(String aggregateId, int shardCount) {
        if (aggregateId == null || aggregateId.isBlank()) {
            throw new IllegalArgumentException("aggregateId must not be blank");
        }
        if (shardCount <= 0) {
            throw new IllegalArgumentException("shardCount must be > 0");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(aggregateId.getBytes(StandardCharsets.UTF_8));
            long unsigned = Integer.toUnsignedLong(ByteBuffer.wrap(hash, 0, 4).getInt());
            return (int) (unsigned % shardCount);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
