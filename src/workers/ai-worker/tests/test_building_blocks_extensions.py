"""Tests for modular Python building block extensions (Security, HTTP Client, Observability, gRPC)."""

from __future__ import annotations

import asyncio

import pytest
from commerce_common import (
    CommandHandler,
    ErrorCode,
    GrpcStatusName,
    NotFoundException,
    QueryHandler,
    ValidationException,
    build_propagated_headers,
    is_allowed_baggage_key,
    map_exception_to_grpc_status,
    normalize_jwt_claims,
)


def test_normalize_jwt_claims_rejects_spa_id_token_audience() -> None:
    with pytest.raises(ValidationException):
        normalize_jwt_claims({"sub": "user-123", "aud": "commerce-web-spa"})


def test_normalize_jwt_claims_merges_keycloak_roles_and_scopes() -> None:
    caller = normalize_jwt_claims(
        {
            "sub": "user-123",
            "aud": ["commerce-api"],
            "azp": "commerce-web-spa",
            "roles": ["CUSTOMER"],
            "realm_access": {"roles": ["MERCHANT_ADMIN"]},
            "scope": "orders.read orders.write",
        }
    )

    assert caller.subject == "user-123"
    assert caller.client_id == "commerce-web-spa"
    assert caller.roles == frozenset({"CUSTOMER", "MERCHANT_ADMIN"})
    assert caller.scopes == frozenset({"orders.read", "orders.write"})


def test_build_propagated_headers_requires_non_empty_inputs() -> None:
    headers = build_propagated_headers("corr-123", "tok-abc")
    assert headers["X-Correlation-Id"] == "corr-123"
    assert headers["Authorization"] == "Bearer tok-abc"

    with pytest.raises(ValueError):
        build_propagated_headers("corr-123", "   ")


def test_observability_zero_trust_baggage_filter() -> None:
    assert not is_allowed_baggage_key("sub")
    assert not is_allowed_baggage_key("roles")
    assert not is_allowed_baggage_key("fault.target")
    assert is_allowed_baggage_key("tenant.tier")


def test_grpc_exception_mapper_aligns_with_adr0013() -> None:
    status, detail, error_code = map_exception_to_grpc_status(
        NotFoundException(ErrorCode.PRODUCT_NOT_FOUND, "Product missing")
    )
    assert status == GrpcStatusName.NOT_FOUND
    assert detail == "Product missing"
    assert error_code == ErrorCode.PRODUCT_NOT_FOUND.value


class _SampleCommandHandler:
    async def handle(self, command: str) -> str:
        return f"cmd:{command}"


class _SampleQueryHandler:
    async def handle(self, query: str) -> str:
        return f"query:{query}"


def test_cqrs_protocols_dispatch_cleanly() -> None:
    cmd_handler: CommandHandler[str, str] = _SampleCommandHandler()
    query_handler: QueryHandler[str, str] = _SampleQueryHandler()

    assert asyncio.run(cmd_handler.handle("create")) == "cmd:create"
    assert asyncio.run(query_handler.handle("42")) == "query:42"
