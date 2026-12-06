using System.Security.Claims;
using System.Text.Json;
using Commerce.BuildingBlocks.Core.Security;
using Commerce.BuildingBlocks.Exceptions;

namespace Commerce.BuildingBlocks.Security;

/// <summary>
/// Implements the 5-step Keycloak-compatible claim normalization pipeline (<c>CH-05</c>, <c>ADR-0006</c>):
/// separates <c>id_token</c> (<c>aud: commerce-web-spa</c>) from <c>access_token</c> (<c>aud: commerce-api</c>),
/// extracts <c>sub</c>, resolves <c>client_id</c>/<c>azp</c>, merges <c>roles</c> + <c>realm_access.roles</c>,
/// and parses space-delimited <c>scope</c>.
/// </summary>
public static class JwtClaimNormalizer
{
    public static AuthenticatedCaller Normalize(
        ClaimsPrincipal principal,
        string expectedAudience = OidcSecurityOptions.DefaultExpectedAudience)
    {
        ArgumentNullException.ThrowIfNull(principal);

        var claims = principal.Claims.ToList();

        // Step 1: Enforce expected API audience (reject id_token sent to resource servers)
        var audiences = claims
            .Where(c => c.Type is "aud" or ClaimTypes.Actor)
            .Select(c => c.Value)
            .ToHashSet(StringComparer.Ordinal);

        if (!audiences.Contains(expectedAudience))
        {
            throw new ValidationException(
                ErrorCode.INVALID_ARGUMENT,
                $"Token audience does not include '{expectedAudience}'.");
        }

        // Step 2: Require non-empty subject
        var subject = claims.FirstOrDefault(c => c.Type is "sub" or ClaimTypes.NameIdentifier)?.Value;
        if (string.IsNullOrWhiteSpace(subject))
        {
            throw new ValidationException(
                ErrorCode.INVALID_ARGUMENT,
                "Verified access token is missing required 'sub' claim.");
        }

        // Step 3: Resolve client_id / azp
        var clientId = claims.FirstOrDefault(c => c.Type == "client_id")?.Value
            ?? claims.FirstOrDefault(c => c.Type == "azp")?.Value;

        // Step 4: Merge flat 'roles', ClaimTypes.Role, and Keycloak 'realm_access.roles' JSON
        var roles = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        foreach (var claim in claims)
        {
            if (claim.Type is "roles" or "role" or ClaimTypes.Role)
            {
                if (!string.IsNullOrWhiteSpace(claim.Value))
                {
                    roles.Add(claim.Value.Trim());
                }
            }
            else if (claim.Type == "realm_access" && !string.IsNullOrWhiteSpace(claim.Value))
            {
                ExtractRealmAccessRoles(claim.Value, roles);
            }
        }

        // Step 5: Parse space-delimited OAuth2 scopes
        var scopes = new HashSet<string>(StringComparer.Ordinal);
        foreach (var scopeClaim in claims.Where(c => c.Type == "scope"))
        {
            foreach (var token in scopeClaim.Value.Split(' ', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries))
            {
                scopes.Add(token);
            }
        }

        return new AuthenticatedCaller(subject, clientId, roles, scopes, expectedAudience);
    }

    private static void ExtractRealmAccessRoles(string rawJson, HashSet<string> target)
    {
        try
        {
            using var doc = JsonDocument.Parse(rawJson);
            if (doc.RootElement.ValueKind == JsonValueKind.Object
                && doc.RootElement.TryGetProperty("roles", out var rolesElement)
                && rolesElement.ValueKind == JsonValueKind.Array)
            {
                foreach (var item in rolesElement.EnumerateArray())
                {
                    var role = item.GetString();
                    if (!string.IsNullOrWhiteSpace(role))
                    {
                        target.Add(role.Trim());
                    }
                }
            }
        }
        catch (JsonException)
        {
            // Ignore malformed optional realm_access JSON; explicit authorization policies remain fail-closed.
        }
    }
}
