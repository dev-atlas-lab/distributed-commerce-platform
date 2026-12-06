using System.Diagnostics;

namespace Commerce.BuildingBlocks.Observability;

public sealed class ObservabilityOptions
{
    public string ServiceName { get; set; } = string.Empty;
    public string OtlpEndpoint { get; set; } = "http://localhost:4317";
    public bool EnableBaggageZeroTrustFilter { get; set; } = true;
}

/// <summary>
/// Shared OpenTelemetry constants and <c>CH-07</c> zero-trust baggage guard (<c>ADR-0011</c>).
/// W3C baggage MUST NEVER carry authentication, authorization, or arbitrary fault-targeting claims.
/// </summary>
public static class PlatformTelemetry
{
    public static readonly IReadOnlySet<string> ForbiddenAuthBaggageKeys = new HashSet<string>(StringComparer.OrdinalIgnoreCase)
    {
        "sub",
        "user_id",
        "customer_id",
        "role",
        "roles",
        "scope",
        "scopes",
        "authorization",
        "fault.target"
    };

    public static ActivitySource CreateActivitySource(string serviceName)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(serviceName);
        return new ActivitySource($"Commerce.{serviceName.Trim()}");
    }

    public static bool IsAllowedBaggageKey(string key)
    {
        if (string.IsNullOrWhiteSpace(key))
        {
            return false;
        }

        return !ForbiddenAuthBaggageKeys.Contains(key.Trim());
    }
}
