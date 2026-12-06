namespace Commerce.BuildingBlocks.Core.Messaging;

/// <summary>
/// Port for persisting integration events to the local <c>outbox_messages</c> table within the caller's transaction (<c>ADR-0003</c>).
/// </summary>
public interface IOutboxWriter
{
    Task EnqueueAsync<TPayload>(
        string topic,
        string partitionKey,
        IntegrationEventEnvelope<TPayload> envelope,
        IReadOnlyDictionary<string, string>? headers = null,
        CancellationToken cancellationToken = default);
}

/// <summary>
/// Port for idempotent consumer tracking (<c>inbox_messages</c> + <c>inbox_deferred_events</c>, <c>CH-04</c>).
/// </summary>
public interface IInboxStore
{
    Task<bool> TryRecordAppliedAsync(
        Guid eventId,
        string consumerGroup,
        string eventType,
        string aggregateType,
        string aggregateId,
        long aggregateVersion,
        CancellationToken cancellationToken = default);
}
