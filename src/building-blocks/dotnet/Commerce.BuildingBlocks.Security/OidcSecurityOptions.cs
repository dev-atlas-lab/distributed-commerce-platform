namespace Commerce.BuildingBlocks.Security;

/// <summary>
/// Configuration for OIDC / RFC 9068 OAuth2 resource server validation (<c>ADR-0006</c>, <c>CH-05</c>).
/// </summary>
public sealed class OidcSecurityOptions
{
    public const string DefaultExpectedAudience = "commerce-api";

    public string Authority { get; set; } = string.Empty;
    public string JwksUri { get; set; } = string.Empty;
    public string ExpectedAudience { get; set; } = DefaultExpectedAudience;
    public IReadOnlySet<string> AllowedAuthorizedParties { get; set; } =
        new HashSet<string>(StringComparer.Ordinal) { "commerce-web-spa", "commerce-ai-worker" };
}
