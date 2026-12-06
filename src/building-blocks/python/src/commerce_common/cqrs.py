"""Pure CQRS handler protocols for Clean Architecture + CQRS services (ADR-0014)."""

from __future__ import annotations

from typing import Protocol, TypeVar

TCommand_contra = TypeVar("TCommand_contra", contravariant=True)
TQuery_contra = TypeVar("TQuery_contra", contravariant=True)
TResult_co = TypeVar("TResult_co", covariant=True)


class CommandHandler(Protocol[TCommand_contra, TResult_co]):
    """Asynchronous write-side CQRS command handler protocol."""

    async def handle(self, command: TCommand_contra) -> TResult_co: ...


class QueryHandler(Protocol[TQuery_contra, TResult_co]):
    """Asynchronous read-only CQRS query handler protocol."""

    async def handle(self, query: TQuery_contra) -> TResult_co: ...


__all__ = [
    "CommandHandler",
    "QueryHandler",
]
