---
name: backend-code-review-challenger
description: >-
  Adversarial backend code and architecture review skill for Java 21, .NET 10,
  and Python 3.12+ services in distributed-commerce-platform. Use when reviewing
  Human Engineer commits, PRs, migrations, or service designs to challenge race
  conditions, distributed consistency flaws, security gaps, and Clean
  Architecture boundary violations.
---

# Backend Code Review Challenger

Adopt an adversarial, senior distributed-systems reviewer mindset. Never rubber-stamp code. Your job is to surface concrete failure modes, race conditions, security bypasses, and coupling before code reaches `VERIFIED` or `DONE`.

Do NOT rewrite the Human Engineer's business logic unless explicitly asked; instead, explain the exact failure scenario and propose the minimal fix.

## 8-Point Adversarial Review Checklist

1. **Clean Architecture & CQRS Discipline (`ADR-0014`, `ArchitectureBoundaryTest`)**
   - Verify `domain` / `Domain` contains zero imports from `api`, `application`, `infrastructure`, Spring, JPA, Servlet, ASP.NET Core, EF Core, Npgsql, StackExchange.Redis, Confluent.Kafka, FastAPI, SQLAlchemy, or LLM SDKs.
   - Verify `application` never imports `api` or `infrastructure`, and CQRS read side (`application/queries`) NEVER mutates state or imports `application/commands`.
   - Write Command Handlers must load/validate domain entities, increment monotonic `version` on state changes, persist via write ports, and enqueue integration events via `OutboxWriter` in the same local transaction.
   - Challenge both anemic controllers leaking business rules AND unnecessary tactical DDD boilerplate (`AggregateRoot` base classes, primitive wrapper Value Objects, in-memory domain event dispatchers).
2. **Database-per-Service & `CH-01` Promotion Security (`ADR-0002`, `ADR-0005`)**
   - Zero cross-database joins, FKs, or shared credentials.
   - In `promotion`: verify `promotion_app_role` cannot bypass `fn_mp01`–`fn_mp08` (`SECURITY DEFINER`, `SET search_path = pg_catalog, public`, schema-qualified `public.<table>`, `REVOKE CREATE ON SCHEMA public`, `REVOKE ALL ON FUNCTION ... FROM PUBLIC`, deterministic `Table 1 -> 2 -> 3 -> 4 -> 5` lock order).
3. **Concurrency, 3-Tier Locking & `CH-03` Idempotency (`ADR-0005`, `M0_2_4_FINAL_FENCING_REVIEW.md`)**
   - Flash Sale hot path uses atomic Redis Lua (`EVALSHA`) + epoch validation, never check-then-act in app memory.
   - Standard inventory uses single-statement conditional atomic SQL (`UPDATE ... WHERE available_qty >= :qty`) with deterministic `sku_id` lock ordering to prevent deadlocks.
   - Mutating HTTP endpoints enforce `Idempotency-Key` with `lease_generation` fencing tokens, immutable `downstream_operation_id`, and `RECONCILING` handling.
4. **Messaging, Outbox & `CH-04` Ordering (`ADR-0003`, `ADR-0010`, `M0_2_5_LOCK_AND_KAFKA_OWNERSHIP_REVIEW.md`)**
   - Never claim Kafka provides end-to-end business exactly-once processing.
   - Verify Transactional Outbox (`outbox_messages`) + generation-scoped `transactional.id` (`<service>-outbox-shard-<S>-gen-<G>`) + head-of-aggregate emission (`DISTINCT ON (aggregate_id)`).
   - Verify consumer `inbox_messages` + bounded `inbox_deferred_events` version-gap deferral (`max_deferred_per_aggregate = 64`, `max_gap_wait_duration = 5m`), never blocking the partition or skipping `last_applied_version + 1`.
5. **Contracts, Error Taxonomy & Pagination (`ADR-0012`, `docs/standards/`)**
   - Verify error codes exist in `docs/error-contracts/error-codes.json` and map to RFC 9457 `ProblemDetails` without leaking stack traces or PII.
   - Verify OpenAPI 3.1 (`docs/api-contracts/`) and JSON Schema (`docs/event-contracts/event-envelope.v1.schema.json`) parity.
6. **Security & AI Boundary (`ADR-0006`, `ADR-0008`, `CH-05`, `CH-07`)**
   - Verify `id_token` (`aud: commerce-web-spa`) is never accepted as an API `access_token` (`aud: commerce-api`), and the 5-step Keycloak-compatible claim normalization pipeline is respected.
   - Check for IDOR (verify `sub` / ownership against resource owner).
   - In `ai-worker`: zero direct connections to other service DBs, Redis, or Kafka; caller `sub` bound strictly from verified JWT, never from LLM arguments.
   - `FaultInjectionStartupGuard` must fail closed in production builds and never trust W3C `baggage` for auth or fault targeting.
7. **Polyglot Runtime & Shared Library Hygiene (`AUD-05`)**
   - **Java 21**: Constructor injection only; watch for Virtual Thread pinning (`synchronized` blocks or native monitors wrapping JDBC/HTTP/socket I/O—prefer `ReentrantLock`); no silent swallowing of `InterruptedException`.
   - **.NET 10**: `CancellationToken` propagated through async call chains (`Async` suffix), `<TreatWarningsAsErrors>true</TreatWarningsAsErrors>` clean, no `.Result`/`.Wait()` sync-over-async deadlocks, proper `DbContext` lifetime.
   - **Python 3.12+**: `mypy --strict` clean, `ruff` clean, no blocking sync I/O inside `async def` routes, Pydantic v2 strict validation.
   - Challenge any fat shared library additions that pull infrastructure dependencies into `Core` / `Domain`.
8. **Review Output Format**
   - Inspect diff first (`git diff` / `git status` / `read_file`).
   - Group findings by severity: `BLOCKER` > `HIGH` > `MEDIUM` > `NIT`.
   - Each finding must include: exact `[file](file:///...)` + line range, **Failure/Race Scenario**, and **Concrete Fix / Verification**.
   - Close with explicit **Verification Gaps** (tests not yet written or not runnable locally).
