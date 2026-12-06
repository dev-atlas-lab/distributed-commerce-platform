# ADR-0014: Clean Architecture & CQRS Without Tactical DDD

- **Status:** `ACCEPTED`
- **Date:** `2026-12-06`
- **Deciders:** Human Architect, Solution Architect Agent

## 1. Context & Problem

Early `M0` documentation (`ADR-0001` and `docs/domain/DOMAIN_MODEL.md`) described internal service structure using tactical Domain-Driven Design (DDD) constructs (`AggregateRoot`, wrapper Value Objects for every primitive ID/string, in-memory `DomainEvent` collections with `pullDomainEvents()`).

As the Human Engineer begins implementing `M1+` backend features across `Java 21`, `.NET 10`, and `Python 3.12+`, tactical DDD boilerplate introduces unnecessary ceremony (dozens of wrapper classes, extra mapping layers, and indirection via in-memory domain events) without improving distributed reliability or clarity. The Human Architect explicitly decided to **drop tactical DDD** and standardize on **Clean Architecture + CQRS**.

## 2. Options Considered

- **Option A: Keep Full Tactical DDD (`AggregateRoot`, Value Object wrappers, in-memory Domain Events)**
  - *Cons:* Heavy boilerplate per entity, verbose mapping between wrapper Value Objects and DTOs/SQL rows, slower backend delivery for a solo/lead Human Engineer.
- **Option B: Clean Architecture + Explicit CQRS (No Tactical DDD)**
  - *Pros:* Keeps strict 4-layer dependency direction (`api -> application -> domain <- infrastructure`), separates write models (`commands/`) from lean read DTO queries (`queries/`), eliminates wrapper Value Object boilerplate, and integrates directly with Transactional Outbox (`OutboxWriter`) inside Command Handlers.
  - *Cons:* Requires automated boundary enforcement (`ArchitectureBoundaryTest`) so `queries/` never call `commands/` and `domain/` stays framework-free.

## 3. Decision (`ACCEPTED`)

Adopt **Option B — Clean Architecture + CQRS (No Tactical DDD)** across all backend services (`Java 21`, `.NET 10`, `Python 3.12+`), superseding tactical DDD conventions in [`ADR-0001`](ADR-0001-polyglot-microservices-and-service-boundaries.md) and [`docs/domain/DOMAIN_MODEL.md`](../domain/DOMAIN_MODEL.md) while **preserving 100% of service boundaries and business/data invariants**:

1. **`domain/` (`Domain/`) — Pure Entities & Business Rules (No DDD Ceremony)**:
   - Contains plain framework-free domain entities/models, status enums, and pure business validation/state-transition rules.
   - Use standard language primitives (`UUID`/`Guid`, `String`/`string`, `Instant`/`DateTimeOffset`, `BigDecimal`/`decimal`) unless a compound value truly owns invariant behavior (e.g., `Money(amount, currency)`).
   - **No** mandatory wrapper Value Objects (`ProductId`, `Slug`, `SkuCode`), **no** `AggregateRoot` base classes, and **no** in-memory `DomainEvent` / `pullDomainEvents()` dispatching.
2. **`application/` (`Application/`) — Explicit CQRS (`commands/`, `queries/`, `ports/`)**:
   - **`commands/` (`Commands/`)**: Write use cases (`ICommand` / `ICommandHandler` or `Command` / `CommandHandler`). A Command Handler loads/validates entities, executes state transitions, increments monotonic `version` (`>= 1`) when state changes, persists via write ports, and enqueues integration events directly through `OutboxWriter` in the same local transaction (`ADR-0003`, `CH-04`).
   - **`queries/` (`Queries/`)**: Read-only use cases (`IQuery` / `IQueryHandler` or `Query` / `QueryHandler`) returning lightweight read DTOs/projections via read ports, PostgreSQL FTS, Redis cache-aside, or gRPC read snapshots (`ADR-0013`). **Queries MUST NEVER mutate state or import/depend on `commands/`.**
   - **`ports/` (`Ports/`)**: Outbound interfaces (`*WriteRepository`, `*ReadRepository`, search/cache/client ports) implemented by `infrastructure/`.
3. **`infrastructure/` (`Infrastructure/`)**:
   - Implements `application/ports/` (PostgreSQL JDBC/EF Core/SQLAlchemy adapters, Transactional Outbox/Inbox Kafka adapters, Redis cache/Lua adapters, gRPC clients).
4. **`api/` (`Api/`)**:
   - Inbound REST controllers / Minimal APIs / FastAPI routers and gRPC service endpoints dispatching strictly to Command Handlers or Query Handlers.

## 4. Consequences & Trade-offs

- **Positive:**
  - Faster, cleaner backend code with minimal boilerplate while keeping 100% testability of `domain/` rules and `application/` CQRS handlers.
  - Read paths (`queries/`) bypass write entities completely, enabling fast DTO projections, FTS queries, and Redis cache-aside without ORM entity hydration overhead.
- **Negative / Operational Cost:**
  - Developers must respect CQRS split (`commands` vs `queries`) consistently; enforced via `ArchitectureBoundaryTest` (`application` cannot import `api`/`infrastructure`; `queries` cannot import `commands`).

## 5. Rejected Alternatives

- **Option A (Tactical DDD):** Rejected by Human Architect because wrapper Value Objects and in-memory domain event dispatchers add unnecessary ceremony over Transactional Outbox + explicit CQRS.
