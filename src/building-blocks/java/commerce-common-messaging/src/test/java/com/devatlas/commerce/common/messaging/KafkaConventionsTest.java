package com.devatlas.commerce.common.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class KafkaConventionsTest {

    @Test
    void shouldBuildCh04TransactionalIdAndTopics() {
        assertThat(KafkaConventions.buildTransactionalId("order-service", 3, 7))
                .isEqualTo("order-service-outbox-shard-3-gen-7");
        assertThat(KafkaConventions.buildRetryTopic("commerce.order.events.v1", "inventory-service"))
                .isEqualTo("commerce.order.events.v1.inventory-service.retry.1m");
        assertThat(KafkaConventions.buildDlqTopic("commerce.order.events.v1", "inventory-service"))
                .isEqualTo("commerce.order.events.v1.inventory-service.dlq.v1");
        assertThat(KafkaConventions.computeShardId("order-999", 16)).isBetween(0, 15);
    }
}
