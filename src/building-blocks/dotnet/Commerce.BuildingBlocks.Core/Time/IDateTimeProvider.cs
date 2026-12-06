namespace Commerce.BuildingBlocks.Core.Time;

/// <summary>
/// Abstraction over system UTC clock for deterministic unit testing.
/// </summary>
public interface IDateTimeProvider
{
    DateTimeOffset UtcNow { get; }
}

public sealed class SystemDateTimeProvider : IDateTimeProvider
{
    public DateTimeOffset UtcNow => DateTimeOffset.UtcNow;
}
