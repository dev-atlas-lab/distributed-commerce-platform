package com.devatlas.commerce.common.messaging;

import java.util.UUID;

/**
 * Port for idempotent consumer tracking ({@code inbox_messages}, CH-04).
 */
public interface InboxStore {

    boolean tryRecordApplied(
            UUID eventId,
            String consumerGroup,
            String eventType,
            String aggregateType,
            String aggregateId,
            long aggregateVersion);
}
