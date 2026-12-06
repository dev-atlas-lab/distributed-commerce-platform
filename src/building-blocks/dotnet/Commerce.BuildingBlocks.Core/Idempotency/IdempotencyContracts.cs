namespace Commerce.BuildingBlocks.Core.Idempotency;

/// <summary>
/// Lifecycle states for <c>CH-03</c> fenced two-class HTTP idempotency (<c>idempotency_records</c>).
/// </summary>
public enum IdempotencyStatus
{
    Started,
    Reconciling,
    CompletedSuccess,
    CompletedRetryableError,
    CompletedTerminalError,
    ManualInterventionRequired
}

public sealed record IdempotencyRecord(
    Guid ScopeOwnerId,
    string EndpointId,
    string IdempotencyKey,
    string PayloadHash,
    IdempotencyStatus Status,
    long LeaseGeneration,
    Guid? DownstreamOperationId,
    int? HttpStatusCode,
    string? ResponsePayloadJson,
    DateTimeOffset LeaseExpiresAt);

public interface IIdempotencyStore
{
    Task<IdempotencyRecord?> GetAsync(
        Guid scopeOwnerId,
        string endpointId,
        string idempotencyKey,
        CancellationToken cancellationToken = default);
}
