namespace Commerce.BuildingBlocks.Core.Security;

/// <summary>
/// Normalized caller identity derived strictly from verified OAuth2/OIDC <c>access_token</c> claims (<c>CH-05</c>).
/// </summary>
public sealed record AuthenticatedCaller(
    string Subject,
    string? ClientId,
    IReadOnlySet<string> Roles,
    IReadOnlySet<string> Scopes,
    string Audience);
