using Commerce.BuildingBlocks.Exceptions;
using Grpc.Core;

namespace Commerce.BuildingBlocks.Grpc;

public static class GrpcMetadataKeys
{
    public const string CorrelationId = "x-correlation-id";
    public const string Authorization = "authorization";
    public const string ErrorCode = "x-error-code";
}

public sealed class GrpcClientOptions
{
    public TimeSpan DefaultDeadline { get; set; } = TimeSpan.FromSeconds(3);
    public bool UseHeadlessRoundRobin { get; set; } = true;
}

/// <summary>
/// Maps cross-language exceptions (<c>ADR-0012</c>) to gRPC <see cref="RpcException"/> status codes
/// and safe trailing <c>x-error-code</c> metadata (<c>ADR-0013</c>).
/// </summary>
public static class GrpcExceptionMapper
{
    private const string DefaultInfrastructureMessage =
        "An infrastructure error occurred while processing the RPC.";

    public static RpcException ToRpcException(Exception exception, string? correlationId = null)
    {
        ArgumentNullException.ThrowIfNull(exception);

        var (statusCode, detail, errorCode) = exception switch
        {
            ValidationException valEx => (StatusCode.InvalidArgument, valEx.Message, valEx.ErrorCode),
            NotFoundException notFoundEx => (StatusCode.NotFound, notFoundEx.Message, notFoundEx.ErrorCode),
            ConflictException conflictEx => (StatusCode.Aborted, conflictEx.Message, conflictEx.ErrorCode),
            DomainException domainEx => (StatusCode.FailedPrecondition, domainEx.Message, domainEx.ErrorCode),
            InfrastructureException infraEx => (StatusCode.Unavailable, DefaultInfrastructureMessage, infraEx.ErrorCode),
            ArgumentException argEx => (StatusCode.InvalidArgument, argEx.Message, "INVALID_ARGUMENT"),
            _ => (StatusCode.Internal, "An unexpected internal RPC error occurred.", "INTERNAL_SERVER_ERROR")
        };

        var trailers = new Metadata
        {
            { GrpcMetadataKeys.ErrorCode, errorCode }
        };

        if (!string.IsNullOrWhiteSpace(correlationId))
        {
            trailers.Add(GrpcMetadataKeys.CorrelationId, correlationId);
        }

        return new RpcException(new Status(statusCode, detail), trailers);
    }
}
