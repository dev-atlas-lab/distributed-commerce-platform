using System.Security.Claims;
using Commerce.BuildingBlocks.Caching;
using Commerce.BuildingBlocks.Core.Cqrs;
using Commerce.BuildingBlocks.Exceptions;
using Commerce.BuildingBlocks.Grpc;
using Commerce.BuildingBlocks.Messaging;
using Commerce.BuildingBlocks.Observability;
using Commerce.BuildingBlocks.Security;
using Grpc.Core;
using Xunit;

namespace Commerce.BuildingBlocks.Tests;

public sealed class ModularBuildingBlocksTests
{
    [Fact]
    public void JwtClaimNormalizer_ShouldRejectSpaIdTokenAudience()
    {
        var principal = new ClaimsPrincipal(new ClaimsIdentity(
        [
            new Claim("sub", "user-123"),
            new Claim("aud", "commerce-web-spa")
        ]));

        var ex = Assert.Throws<ValidationException>(() => JwtClaimNormalizer.Normalize(principal));
        Assert.Equal(ErrorCode.INVALID_ARGUMENT.AsString(), ex.ErrorCode);
    }

    [Fact]
    public void JwtClaimNormalizer_ShouldNormalizeKeycloakClaimsAndScopes()
    {
        var principal = new ClaimsPrincipal(new ClaimsIdentity(
        [
            new Claim("sub", "user-123"),
            new Claim("aud", "commerce-api"),
            new Claim("azp", "commerce-web-spa"),
            new Claim("roles", "CUSTOMER"),
            new Claim("realm_access", "{\"roles\":[\"MERCHANT_ADMIN\",\"OPS_ADMIN\"]}"),
            new Claim("scope", "orders.read orders.write")
        ]));

        var caller = JwtClaimNormalizer.Normalize(principal);

        Assert.Equal("user-123", caller.Subject);
        Assert.Equal("commerce-web-spa", caller.ClientId);
        Assert.Contains("CUSTOMER", caller.Roles);
        Assert.Contains("MERCHANT_ADMIN", caller.Roles);
        Assert.Contains("OPS_ADMIN", caller.Roles);
        Assert.Contains("orders.read", caller.Scopes);
        Assert.Contains("orders.write", caller.Scopes);
    }

    [Fact]
    public void KafkaConventions_ShouldBuildCh04TransactionalIdAndTopicNames()
    {
        Assert.Equal(
            "order-service-outbox-shard-3-gen-7",
            KafkaConventions.BuildTransactionalId("order-service", 3, 7));

        Assert.Equal(
            "commerce.order.events.v1.inventory-service.retry.1m",
            KafkaConventions.BuildRetryTopic("commerce.order.events.v1", "inventory-service"));

        Assert.Equal(
            "commerce.order.events.v1.inventory-service.dlq.v1",
            KafkaConventions.BuildDlqTopic("commerce.order.events.v1", "inventory-service"));

        var shard = KafkaConventions.ComputeShardId("order-999", 16);
        Assert.InRange(shard, 0, 15);
    }

    [Fact]
    public void CachingConventions_ShouldBuildKeyAndApplyBoundedJitter()
    {
        Assert.Equal("catalog:sku:IPHONE-16", CacheKeyBuilder.Build("catalog", "sku", "IPHONE-16"));
        Assert.Throws<ArgumentException>(() => CacheKeyBuilder.Build("catalog:bad", "sku", "1"));

        var baseTtl = TimeSpan.FromSeconds(100);
        Assert.Equal(TimeSpan.FromSeconds(90), CacheTtlJitter.Apply(baseTtl, 0.10d, 0.0d));
        Assert.Equal(TimeSpan.FromSeconds(110), CacheTtlJitter.Apply(baseTtl, 0.10d, 1.0d));
    }

    [Fact]
    public void GrpcExceptionMapper_ShouldMapDomainExceptionsAndTrailers()
    {
        var rpcEx = GrpcExceptionMapper.ToRpcException(
            new NotFoundException(ErrorCode.PRODUCT_NOT_FOUND, "Product missing"),
            "corr-123");

        Assert.Equal(StatusCode.NotFound, rpcEx.StatusCode);
        Assert.Equal("PRODUCT_NOT_FOUND", rpcEx.Trailers.GetValue(GrpcMetadataKeys.ErrorCode));
        Assert.Equal("corr-123", rpcEx.Trailers.GetValue(GrpcMetadataKeys.CorrelationId));
    }

    [Fact]
    public void PlatformTelemetry_ShouldBlockZeroTrustAuthBaggageKeys()
    {
        Assert.False(PlatformTelemetry.IsAllowedBaggageKey("sub"));
        Assert.False(PlatformTelemetry.IsAllowedBaggageKey("roles"));
        Assert.False(PlatformTelemetry.IsAllowedBaggageKey("fault.target"));
        Assert.True(PlatformTelemetry.IsAllowedBaggageKey("tenant.tier"));
    }

    private sealed record SampleCommand(string Name) : ICommand;

    private sealed class SampleCommandHandler : ICommandHandler<SampleCommand, Unit>
    {
        public Task<Unit> HandleAsync(SampleCommand command, CancellationToken cancellationToken = default)
        {
            Assert.Equal("create", command.Name);
            return Task.FromResult(Unit.Value);
        }
    }

    private sealed record SampleQuery(string Id) : IQuery<string>;

    private sealed class SampleQueryHandler : IQueryHandler<SampleQuery, string>
    {
        public Task<string> HandleAsync(SampleQuery query, CancellationToken cancellationToken = default)
            => Task.FromResult($"view:{query.Id}");
    }

    [Fact]
    public async Task CqrsContracts_ShouldDispatchCommandsAndQueriesCleanly()
    {
        var cmdResult = await new SampleCommandHandler().HandleAsync(new SampleCommand("create"));
        var queryResult = await new SampleQueryHandler().HandleAsync(new SampleQuery("42"));

        Assert.Equal(Unit.Value, cmdResult);
        Assert.Equal("view:42", queryResult);
    }
}
