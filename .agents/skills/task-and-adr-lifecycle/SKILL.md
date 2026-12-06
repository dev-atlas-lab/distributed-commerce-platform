---
name: task-and-adr-lifecycle
description: >-
  Drafts and validates Architecture Decision Records (ADRs), backlog tasks, and
  implementation briefs in distributed-commerce-platform. Use when proposing a
  new ADR (e.g., gRPC, messaging, caching), adding a task to BACKLOG.md, or
  preparing an implementation brief under docs/implementation/.
---

# Task & ADR Lifecycle

Enforces [`PROJECT_CONSTITUTION.md`](../../../PROJECT_CONSTITUTION.md) §2.2 & §3 governance.

## Drafting a New ADR

1. Read existing ADRs in [`docs/adr/README.md`](../../../docs/adr/README.md) to determine the next sequential ID (currently after `ADR-0012`).
2. Use [`.agents/templates/ADR_TEMPLATE.md`](../../templates/ADR_TEMPLATE.md).
3. Enforce **Why Before What**:
   - Concrete problem being solved.
   - Why simpler alternatives fail.
   - Operational, memory/CPU, and local dev complexity cost.
   - Failure modes (network partition, duplicate delivery, K8s L4 vs L7 LB, etc.) and testing/verification strategy.
4. Set initial `Status` to `PROPOSED` (never `ACCEPTED`). Wait for explicit Human Architect sign-off before transitioning status or implementing.

## Drafting a Task or Implementation Brief

1. Use [`.agents/templates/TASK_TEMPLATE.md`](../../templates/TASK_TEMPLATE.md) for all 13 mandatory sections (`Task ID`, `Business Context`, `Technical Context`, `Objective`, `Scope`, `Dependencies`, `Acceptance Criteria`, `Edge Cases & Failure Modes`, `Security Considerations`, `Test Cases`, `Expected Deliverables`, `Definition of Done`).
2. Keep initial state as `PROPOSED` or `DISCUSSION`.
3. Only the **Human Engineer** transitions a task or ADR to `ACCEPTED` or `DONE`.
