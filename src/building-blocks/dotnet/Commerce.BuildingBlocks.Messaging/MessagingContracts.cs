namespace Commerce.BuildingBlocks.Messaging;

public sealed class MessagingOptions
{
    public const int DefaultShardCount = 16;
    public const int DefaultMaxDeferredPerAggregate = 64;
    public static readonly TimeSpan DefaultMaxGapWaitDuration = TimeSpan.FromMinutes(5);

    public string ServiceName { get; set; } = string.Empty;
    public int ShardCount { get; set; } = DefaultShardCount;
    public int MaxDeferredPerAggregate { get; set; } = DefaultMaxDeferredPerAggregate;
    public TimeSpan MaxGapWaitDuration { get; set; } = DefaultMaxGapWaitDuration;
}

public enum InboxOutcome
{
    Applied,
    IgnoredStale
}

public enum DeferredEventStatus
{
    Deferred,
    Applied,
    ExpiredQuarantined
}

public sealed record OutboxRelayShardLease(
    int ShardId,
    string OwnerId,
    long LeaseEpoch,
    DateTimeOffset LeaseExpiresAt);

public sealed record DeferredEventRecord(
    string ConsumerGroup,
    string AggregateType,
    string AggregateId,
    long AggregateVersion,
    Guid EventId,
    string Topic,
    string PayloadJson,
    string HeadersJson,
    DateTimeOffset FirstSeenAt,
    DateTimeOffset LastCheckedAt,
    int RetryCount,
    DeferredEventStatus Status);
