package com.devatlas.commerce.common.messaging;

import java.time.Duration;

/**
 * Messaging, Outbox relay shard, and CH-04 bounded version-gap deferral defaults.
 */
public class MessagingProperties {

    public static final int DEFAULT_SHARD_COUNT = 16;
    public static final int DEFAULT_MAX_DEFERRED_PER_AGGREGATE = 64;
    public static final Duration DEFAULT_MAX_GAP_WAIT_DURATION = Duration.ofMinutes(5);

    private String serviceName = "";
    private int shardCount = DEFAULT_SHARD_COUNT;
    private int maxDeferredPerAggregate = DEFAULT_MAX_DEFERRED_PER_AGGREGATE;
    private Duration maxGapWaitDuration = DEFAULT_MAX_GAP_WAIT_DURATION;

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public int getShardCount() {
        return shardCount;
    }

    public void setShardCount(int shardCount) {
        this.shardCount = shardCount;
    }

    public int getMaxDeferredPerAggregate() {
        return maxDeferredPerAggregate;
    }

    public void setMaxDeferredPerAggregate(int maxDeferredPerAggregate) {
        this.maxDeferredPerAggregate = maxDeferredPerAggregate;
    }

    public Duration getMaxGapWaitDuration() {
        return maxGapWaitDuration;
    }

    public void setMaxGapWaitDuration(Duration maxGapWaitDuration) {
        this.maxGapWaitDuration = maxGapWaitDuration;
    }
}
