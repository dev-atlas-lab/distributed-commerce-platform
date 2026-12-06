namespace Commerce.BuildingBlocks.Caching;

public sealed class CacheOptions
{
    public string KeyPrefix { get; set; } = string.Empty;
    public TimeSpan DefaultTtl { get; set; } = TimeSpan.FromMinutes(5);
    public double JitterRatio { get; set; } = 0.10d;
}

/// <summary>
/// Builds strictly namespaced Redis keys (<c>&lt;service&gt;:&lt;entity&gt;:&lt;id&gt;</c>) to avoid cross-service collisions.
/// </summary>
public static class CacheKeyBuilder
{
    public static string Build(string servicePrefix, string entity, string identifier)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(servicePrefix);
        ArgumentException.ThrowIfNullOrWhiteSpace(entity);
        ArgumentException.ThrowIfNullOrWhiteSpace(identifier);

        return $"{NormalizeSegment(servicePrefix)}:{NormalizeSegment(entity)}:{NormalizeSegment(identifier)}";
    }

    private static string NormalizeSegment(string segment)
    {
        var trimmed = segment.Trim();
        if (trimmed.Contains(' ') || trimmed.Contains(':'))
        {
            throw new ArgumentException($"Cache key segment '{trimmed}' must not contain whitespace or ':'.", nameof(segment));
        }

        return trimmed;
    }
}

/// <summary>
/// Applies bounded positive/negative TTL jitter to prevent synchronized cache stampedes.
/// </summary>
public static class CacheTtlJitter
{
    public static TimeSpan Apply(TimeSpan baseTtl, double jitterRatio = 0.10d, double? unitSample = null)
    {
        if (baseTtl <= TimeSpan.Zero)
        {
            throw new ArgumentOutOfRangeException(nameof(baseTtl), "Base TTL must be positive.");
        }

        if (jitterRatio is < 0.0d or >= 1.0d)
        {
            throw new ArgumentOutOfRangeException(nameof(jitterRatio), "Jitter ratio must be in [0, 1).");
        }

        if (jitterRatio == 0.0d)
        {
            return baseTtl;
        }

        var sample = unitSample ?? Random.Shared.NextDouble();
        if (sample is < 0.0d or > 1.0d)
        {
            throw new ArgumentOutOfRangeException(nameof(unitSample), "Sample must be in [0, 1].");
        }

        var signedOffset = (sample * 2.0d - 1.0d) * jitterRatio;
        var scaledMs = Math.Max(1.0d, baseTtl.TotalMilliseconds * (1.0d + signedOffset));
        return TimeSpan.FromMilliseconds(scaledMs);
    }
}
