# Git, Commit & Pull Request Conventions (`DCP-STD-GIT-001`)

- **Document ID:** `DCP-STD-GIT-001`
- **Status:** `ACTIVE`
- **Scope:** Entire repository (`distributed-commerce-platform`)

All contributors (Human Engineer and AI Engineering Team) MUST follow these conventions when creating branches, writing commit messages, or preparing Pull Requests.

---

## 1. Branch Naming Convention

Format:
```text
<type>/<scope>-<short-kebab-description>
```

Examples:
- `feat/catalog-product-domain-cqrs`
- `feat/promotion-flashsale-lua-gate`
- `fix/order-saga-idempotency-race`
- `refactor/building-blocks-modular-core`
- `perf/flashsale-k6-spike-suite`
- `docs/adr-0014-clean-arch-cqrs`

Rules:
1. Lowercase kebab-case only (`a-z`, `0-9`, `-`, `/`).
2. Never commit new feature work directly to `main` once feature branches are in use unless explicitly instructed by the Human Engineer.

---

## 2. Commit Message Convention (Conventional Commits 1.0.0)

### 2.1 Format
```text
<type>(<scope>): <imperative lowercase summary <= 72 chars>

- <optional bullet explaining what changed and why>
- <optional bullet noting ADR/invariant impact>

Refs: <optional Task ID / ADR ID>
```

### 2.2 Allowed `<type>` Values

| Type | When to Use |
| :--- | :--- |
| `feat` | New business capability, endpoint, gRPC RPC, or worker feature |
| `fix` | Bug fix, race condition fix, security hardening, or migration fix |
| `refactor` | Code/architecture restructuring without changing external behavior |
| `perf` | Performance improvements or `k6` load/spike test additions |
| `test` | Unit, Testcontainers integration, contract, or `ArchitectureBoundaryTest` additions |
| `docs` | ADRs, specs, implementation briefs, runbooks, or standards |
| `chore` | Maintenance, tooling, or `.agents/` config updates |
| `build` | Maven, `.NET`, `uv`, Vite, or `buf` build configuration changes |
| `ci` | GitHub Actions or verification pipeline workflows |
| `style` | Formatting/lint-only adjustments with zero semantic changes |
| `revert` | Reverting a previous commit (`Refs: <sha>`) |

### 2.3 Canonical `<scope>` Values

- **Architecture / Cross-Cutting**: `arch`, `building-blocks`, `proto`, `contracts`, `security`, `obs`, `deps`, `agents`
- **Services & Apps**: `api-gateway`, `catalog`, `inventory`, `order`, `payment`, `customer`, `promotion`, `notification`, `ai-worker`, `frontend`
- **Infra / Delivery**: `infra`, `docker`, `k8s`, `ci`, `docs`

### 2.4 Examples

Good:
- `feat(catalog): implement Product entity and CQRS commands for M1.3.1`
- `fix(promotion): enforce CH-01 search_path qualification in fn_mp03`
- `perf(flashsale): add k6 100k spike scenario verifying zero oversell`
- `test(arch): enforce CQRS queries-must-not-import-commands rule`

Bad:
- `update code` *(missing type/scope, vague)*
- `feat: Fix bug and add tests and update docs` *(missing scope, capitalized, non-atomic)*

### 2.5 Mandatory Git Hygiene
1. Keep commits atomic (one logical change per commit).
2. Never stage or commit `.env`, `*.pem`, `*.key`, `*.pfx`, `*.p12`, credentials, or build outputs (`bin/`, `obj/`, `target/`, `.venv/`, `node_modules/`).

---

## 3. Pull Request Convention

1. **PR Title**: Must use the exact Conventional Commit format `<type>(<scope>): <short imperative summary>` (under 72 characters if possible).
2. **PR Description**: Must follow [`.github/pull_request_template.md`](../../.github/pull_request_template.md).
3. **Honest Verification Rule**:
   - Never check a verification box unless that exact command was run after the final commit/edit and passed completely.
   - If a stack could not run locally (e.g., missing `mvn` or `uv` on the current machine), leave its checkbox unchecked and state `BLOCKED` + the exact reason and command to run in CI.
4. **Human Authority**: Never merge, push, or transition `BACKLOG.md` / ADR status to `ACCEPTED` or `DONE` without explicit Human approval.
