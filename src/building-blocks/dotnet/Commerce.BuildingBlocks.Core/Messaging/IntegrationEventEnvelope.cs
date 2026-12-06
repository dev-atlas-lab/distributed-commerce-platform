namespace Commerce.BuildingBlocks.Core.Messaging;

/// <summary>
/// Canonical integration event envelope matching <c>docs/event-contracts/event-envelope.v1.schema.json</c>.
/// </summary>
public sealed record IntegrationEventEnvelope<TPayload>(
    Guid EventId,
    string EventType,
    int EventVersion,
    string Source,
    string AggregateType,
    string AggregateId,
    long AggregateVersion,
    DateTimeOffset OccurredAt,
    string CorrelationId,
    string? CausationId,
    TPayload Payload);
