"""Authenticated internal HTTP client header propagation helpers (Rule 6 AI Security Boundary)."""

from __future__ import annotations

from dataclasses import dataclass


@dataclass(frozen=True, slots=True)
class InternalHttpClientConfig:
    """Bounded configuration for internal gateway/service HTTP calls."""

    base_url: str
    timeout_seconds: float = 3.0
    max_retries: int = 1


def build_propagated_headers(correlation_id: str, bearer_token: str) -> dict[str, str]:
    """Build outbound headers propagating X-Correlation-Id and verified caller JWT."""
    cleaned_corr = correlation_id.strip()
    cleaned_token = bearer_token.strip()
    if not cleaned_corr:
        raise ValueError("correlation_id must not be blank")
    if not cleaned_token:
        raise ValueError("bearer_token must not be blank")

    auth_value = cleaned_token if cleaned_token.startswith("Bearer ") else f"Bearer {cleaned_token}"
    return {
        "X-Correlation-Id": cleaned_corr,
        "Authorization": auth_value,
    }


__all__ = [
    "InternalHttpClientConfig",
    "build_propagated_headers",
]
