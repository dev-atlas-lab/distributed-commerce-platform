<!--
  PR Title MUST follow Conventional Commits: <type>(<scope>): <short imperative summary>
  See docs/standards/GIT_AND_PR_CONVENTIONS.md for allowed types and scopes.
-->

## Summary
- What changed and why?

## Related Tasks & ADRs
- **Task / Brief:** `N/A` (e.g., `DCP-M1-xxx`, `M1.3.1`)
- **ADR(s):** `N/A` (e.g., `ADR-0013`, `ADR-0014`)

## Type of Change
- [ ] `feat` — New feature or domain capability
- [ ] `fix` — Bug fix, race condition fix, or security patch
- [ ] `refactor` — Structural refactor without changing external behavior
- [ ] `perf` — Performance optimization or `k6` benchmark suite
- [ ] `test` — Unit, integration (Testcontainers), contract, or architecture tests
- [ ] `docs` — Architecture docs, ADRs, briefs, or standards
- [ ] `chore` / `ci` / `infra` — Build, dependencies, Docker, Kubernetes, or agent config

## Architecture & Security Checklist
- [ ] **Clean Architecture + CQRS (`ADR-0014`)**: `domain` is pure (zero framework/DB imports); `application` separates `commands/`, `queries/`, and `ports/`; `queries` never mutate state or depend on `commands`.
- [ ] **Database-per-Service (`ADR-0002`)**: Zero cross-database queries, FKs, or shared credentials.
- [ ] **Consistency & Idempotency (`ADR-0003`, `ADR-0005`, `CH-01`..`CH-04`)**: Mutating HTTP endpoints enforce `Idempotency-Key`; Kafka producers/consumers use Transactional Outbox + Inbox (`inbox_messages` / `inbox_deferred_events`). *(Mark N/A if untouched)*
- [ ] **AI Security Boundary (`ADR-0008`, Rule 6)**: `ai-worker` does not connect directly to other service DBs, Redis, or Kafka; caller `sub` comes strictly from verified JWT. *(Mark N/A if untouched)*
- [ ] **Secrets & Build Hygiene**: No `.env`, private keys, credentials, or compiled artifacts (`bin/`, `obj/`, `target/`, `node_modules/`).

## Verification Evidence
> Only check boxes that were actually executed after your final edit. State `BLOCKED` or `N/A` honestly when a toolchain is unavailable locally.

- [ ] **`.NET 10`**: `dotnet build DistributedCommerce.slnx --nologo && dotnet test DistributedCommerce.slnx --nologo --no-build`
- [ ] **`Java 21` + Architecture Boundaries**: `mvn -B test` (includes `ArchitectureBoundaryTest`)
- [ ] **`Python 3.12+`**: `pytest`, `mypy --strict`, `ruff check`
- [ ] **`Frontend (React 19)`**: `npm run typecheck && npm run test && npm run build`
- [ ] **ErrorCode Contract Parity**: `python3 scripts/generate-error-codes.py --check`
- [ ] **Performance / Concurrency (`k6`)**: Reproducible script + raw `p50`/`p95`/`p99` + `oversell == 0` proof attached *(if applicable)*

## Notes for Reviewers / Open Decisions
- Any known verification gaps, follow-ups, or open decisions requiring Human Architect review.
