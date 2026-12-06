---
name: polyglot-verification
description: >-
  Runs and interprets cross-language verification gates across Java 21, .NET 10,
  Python 3.12+, React 19, and error-code contracts in
  distributed-commerce-platform. Use whenever verifying changes, running
  ArchitectureBoundaryTest, or checking build, lint, typecheck, and test parity.
---

# Polyglot Verification

Mirrors [`scripts/verify-foundation.sh`](../../../scripts/verify-foundation.sh) with explicit preflight checks so missing local toolchains are diagnosed cleanly instead of guessed.

## Step 1: Preflight Toolchain Check

Before running language gates, verify available binaries in the current shell (Windows PowerShell or WSL2):
- `python` / `python3`, `uv`
- `java` (JDK 21), `mvn`
- `dotnet` (.NET 10 SDK)
- `node`, `npm`
- `docker` (required for Testcontainers integration suites and local infra)

If a toolchain is missing on Windows host (e.g., `mvn`, `java`, `uv`, `python3`), check whether WSL2 has them configured before concluding a gate is `BLOCKED`.

## Step 2: Verification Gates

Run the relevant gates (or all 5 for cross-cutting changes):

1. **Cross-Language ErrorCode Contract Parity**:
   ```bash
   python3 scripts/generate-error-codes.py --check
   ```
2. **Java 21 + Architecture Boundary Tests**:
   ```bash
   mvn -B test
   ```
   Covers `commerce-building-blocks`, `catalog`, `inventory`, `order`, `payment`, and `tests/architecture` (`ArchitectureBoundaryTest`).
3. **.NET 10 Solution**:
   ```bash
   dotnet build DistributedCommerce.slnx --nologo
   dotnet test DistributedCommerce.slnx --nologo --no-build
   ```
   Remember `<TreatWarningsAsErrors>true</TreatWarningsAsErrors>` is enforced in [`Directory.Build.props`](../../../Directory.Build.props).
4. **Python 3.12+ (`ai-worker` + `commerce-common`)**:
   ```bash
   cd src/workers/ai-worker
   uv run --python 3.12 --extra dev pytest
   uv run --python 3.12 --extra dev mypy src tests ../../building-blocks/python/src
   uv run --python 3.12 --extra dev ruff check . ../../building-blocks/python
   ```
5. **Frontend (`React 19 + TypeScript`)**:
   ```bash
   cd frontend
   npm run typecheck
   npm run test
   npm run build
   ```

## Step 3: Honest Reporting

Report each gate individually with exact command and outcome:
- `PASS` — executed after final edit with 0 errors.
- `FAIL` — executed and failed (include exact failing test/error).
- `BLOCKED` — not executed because required toolchain/runtime (`mvn`, `uv`, `docker`, etc.) is missing in the current environment. Never mark a `BLOCKED` gate as `PASS`.
