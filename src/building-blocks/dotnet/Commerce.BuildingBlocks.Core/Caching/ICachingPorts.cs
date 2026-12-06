namespace Commerce.BuildingBlocks.Core.Caching;

/// <summary>
/// Cache-aside abstraction over distributed cache (<c>Redis 7.4</c>) keeping Domain/Application free of driver dependencies.
/// </summary>
public interface ICacheClient
{
    Task<T?> GetAsync<T>(string key, CancellationToken cancellationToken = default);

    Task SetAsync<T>(string key, T value, TimeSpan ttl, CancellationToken cancellationToken = default);

    Task RemoveAsync(string key, CancellationToken cancellationToken = default);
}

/// <summary>
/// Port for atomic Redis Lua <c>EVALSHA</c> script execution (<c>ADR-0005</c>).
/// </summary>
public interface ILuaScriptExecutor
{
    Task<string?> EvaluateAsync(
        string scriptName,
        IReadOnlyList<string> keys,
        IReadOnlyList<string> args,
        CancellationToken cancellationToken = default);
}
