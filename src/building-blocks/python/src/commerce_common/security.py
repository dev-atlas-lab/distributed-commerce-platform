"""OIDC / RFC 9068 OAuth2 claim normalization helpers (CH-05, ADR-0006, ADR-0008)."""

from __future__ import annotations

from collections.abc import Mapping
from dataclasses import dataclass

from .error_codes import ErrorCode
from .exceptions import ValidationException

DEFAULT_EXPECTED_AUDIENCE = "commerce-api"


@dataclass(frozen=True, slots=True)
class OidcSecurityConfig:
    """Configuration for OIDC/JWKS access-token verification."""

    authority: str = ""
    jwks_uri: str = ""
    expected_audience: str = DEFAULT_EXPECTED_AUDIENCE


@dataclass(frozen=True, slots=True)
class AuthenticatedCaller:
    """Normalized caller identity bound strictly from verified JWT claims, never LLM args."""

    subject: str
    client_id: str | None
    roles: frozenset[str]
    scopes: frozenset[str]
    audience: str


def _extract_string_set(value: object) -> set[str]:
    result: set[str] = set()
    if isinstance(value, str):
        cleaned = value.strip()
        if cleaned:
            result.add(cleaned)
    elif isinstance(value, (list, tuple, set, frozenset)):
        for item in value:
            if isinstance(item, str) and item.strip():
                result.add(item.strip())
    return result


def normalize_jwt_claims(
    claims: Mapping[str, object],
    expected_audience: str = DEFAULT_EXPECTED_AUDIENCE,
) -> AuthenticatedCaller:
    """Apply the CH-05 5-step Keycloak-compatible claim normalization pipeline."""
    audiences = _extract_string_set(claims.get("aud"))
    if expected_audience not in audiences:
        raise ValidationException(
            ErrorCode.INVALID_ARGUMENT,
            f"Token audience does not include '{expected_audience}'.",
        )

    raw_sub = claims.get("sub")
    subject = raw_sub.strip() if isinstance(raw_sub, str) else ""
    if not subject:
        raise ValidationException(
            ErrorCode.INVALID_ARGUMENT,
            "Verified access token is missing required 'sub' claim.",
        )

    raw_client_id = claims.get("client_id")
    raw_azp = claims.get("azp")
    client_id: str | None = None
    if isinstance(raw_client_id, str) and raw_client_id.strip():
        client_id = raw_client_id.strip()
    elif isinstance(raw_azp, str) and raw_azp.strip():
        client_id = raw_azp.strip()

    roles = _extract_string_set(claims.get("roles"))
    realm_access = claims.get("realm_access")
    if isinstance(realm_access, Mapping):
        roles.update(_extract_string_set(realm_access.get("roles")))

    scopes: set[str] = set()
    raw_scope = claims.get("scope")
    if isinstance(raw_scope, str):
        scopes.update(token for token in raw_scope.split() if token)

    return AuthenticatedCaller(
        subject=subject,
        client_id=client_id,
        roles=frozenset(roles),
        scopes=frozenset(scopes),
        audience=expected_audience,
    )


__all__ = [
    "AuthenticatedCaller",
    "DEFAULT_EXPECTED_AUDIENCE",
    "OidcSecurityConfig",
    "normalize_jwt_claims",
]
