"""Cross-language gRPC metadata keys and exception status mapping (ADR-0012, ADR-0013)."""

from __future__ import annotations

from enum import StrEnum

from .exceptions import (
    ConflictException,
    DomainException,
    InfrastructureException,
    NotFoundException,
    ValidationException,
)

GRPC_CORRELATION_ID_KEY = "x-correlation-id"
GRPC_AUTHORIZATION_KEY = "authorization"
GRPC_ERROR_CODE_KEY = "x-error-code"
DEFAULT_GRPC_DEADLINE_SECONDS = 3.0


class GrpcStatusName(StrEnum):
    """Canonical gRPC status codes aligned with Java and .NET building blocks."""

    INVALID_ARGUMENT = "INVALID_ARGUMENT"
    NOT_FOUND = "NOT_FOUND"
    ABORTED = "ABORTED"
    FAILED_PRECONDITION = "FAILED_PRECONDITION"
    UNAVAILABLE = "UNAVAILABLE"
    INTERNAL = "INTERNAL"


def map_exception_to_grpc_status(exc: BaseException) -> tuple[GrpcStatusName, str, str]:
    """Map platform exceptions to (GrpcStatusName, safe_detail, error_code)."""
    if isinstance(exc, ValidationException):
        return GrpcStatusName.INVALID_ARGUMENT, exc.message, exc.error_code
    if isinstance(exc, NotFoundException):
        return GrpcStatusName.NOT_FOUND, exc.message, exc.error_code
    if isinstance(exc, ConflictException):
        return GrpcStatusName.ABORTED, exc.message, exc.error_code
    if isinstance(exc, DomainException):
        return GrpcStatusName.FAILED_PRECONDITION, exc.message, exc.error_code
    if isinstance(exc, InfrastructureException):
        return (
            GrpcStatusName.UNAVAILABLE,
            "An infrastructure error occurred while processing the RPC.",
            exc.error_code,
        )
    if isinstance(exc, ValueError):
        return GrpcStatusName.INVALID_ARGUMENT, str(exc), "INVALID_ARGUMENT"
    return (
        GrpcStatusName.INTERNAL,
        "An unexpected internal RPC error occurred.",
        "INTERNAL_SERVER_ERROR",
    )


__all__ = [
    "DEFAULT_GRPC_DEADLINE_SECONDS",
    "GRPC_AUTHORIZATION_KEY",
    "GRPC_CORRELATION_ID_KEY",
    "GRPC_ERROR_CODE_KEY",
    "GrpcStatusName",
    "map_exception_to_grpc_status",
]
