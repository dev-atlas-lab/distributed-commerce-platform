"""OpenTelemetry defaults and CH-07 zero-trust W3C baggage guard (ADR-0011)."""

from __future__ import annotations

from dataclasses import dataclass

FORBIDDEN_AUTH_BAGGAGE_KEYS: frozenset[str] = frozenset(
    {
        "sub",
        "user_id",
        "customer_id",
        "role",
        "roles",
        "scope",
        "scopes",
        "authorization",
        "fault.target",
    }
)


@dataclass(frozen=True, slots=True)
class ObservabilityConfig:
    """Shared OpenTelemetry configuration for Python workers."""

    service_name: str
    otlp_endpoint: str = "http://localhost:4317"
    enable_baggage_zero_trust_filter: bool = True


def is_allowed_baggage_key(key: str) -> bool:
    """Reject auth, identity, or fault-targeting keys in W3C baggage (CH-07)."""
    cleaned = key.strip().lower()
    if not cleaned:
        return False
    return cleaned not in FORBIDDEN_AUTH_BAGGAGE_KEYS


__all__ = [
    "FORBIDDEN_AUTH_BAGGAGE_KEYS",
    "ObservabilityConfig",
    "is_allowed_baggage_key",
]
