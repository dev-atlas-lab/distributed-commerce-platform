package com.devatlas.commerce.common.messaging;

import java.util.Map;

/**
 * Port for persisting integration events to {@code outbox_messages} within the caller's local transaction (ADR-0003).
 */
public interface OutboxWriter {

    <T> void enqueue(
            String topic,
            String partitionKey,
            IntegrationEventEnvelope<T> envelope,
            Map<String, String> headers);
}
