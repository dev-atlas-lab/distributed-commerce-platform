# ADR-0013: Internal gRPC Communication & Protobuf Contract Governance

- **Status:** `PROPOSED`
- **Date:** `2026-12-06`
- **Deciders:** Human Architect, Solution Architect Agent

## 1. Context & Problem

As `M1+` backend services (`order-service`, `catalog-service`, `inventory-service`, `customer-service`, `promotion-service`) move from scaffolding into feature implementation, certain **internal synchronous queries** on checkout and orchestration hot paths require:
- Strictly typed, schema-governed binary contracts across `Java 21`, `.NET 10`, and `Python 3.12+` without maintaining duplicate hand-written DTOs.
- Predictable low-latency serialization and mandatory RPC deadlines (`order-service -> catalog-service` SKU & unit-price snapshots during checkout; `order-service -> inventory-service` read-only availability check).
- Uniform propagation of `X-Correlation-Id`, W3C `traceparent`, verified `Authorization` Bearer JWTs, and cross-language `ErrorCode` metadata (`ADR-0012`).

At the same time, introducing gRPC indiscriminately creates severe distributed-systems hazards:
1. Replacing asynchronous Kafka Saga flows with chained synchronous gRPC calls creates temporal coupling and cascading outages.
2. Kubernetes default `ClusterIP` Services load-balance at Layer 4 (per TCP connection), which breaks load distribution across long-lived HTTP/2 gRPC connections on multi-pod deployments.

## 2. Options Considered

- **Option A: Keep REST/JSON Only for All Internal Calls**
  - *Pros:* Zero extra build tooling (`protoc`/`buf`), works over L4 Kubernetes Services without HTTP/2 connection-pinning issues.
  - *Cons:* Slower JSON serialization on hot paths, higher risk of DTO drift across Java/.NET/Python unless OpenAPI codegen is strictly wired for every internal endpoint.
- **Option B: Selective Internal gRPC + Buf-Governed Protobuf Contracts (`contracts/proto/`)**
  - *Pros:* Strongly typed, backward-compatibility checked (`buf breaking`), compact HTTP/2 framing, native codegen (`grpc-java`, `Grpc.Tools`, `grpcio-tools`), clean deadline/cancellation propagation.
  - *Cons:* Requires `buf` tooling in CI, explicit Kubernetes Headless Service (`clusterIP: None`) + client-side `round_robin` DNS LB (or L7 proxy), and disciplined boundary enforcement so gRPC never replaces Kafka Sagas.
- **Option C: Replace Kafka Event Flows with gRPC Orchestration**
  - *Rejected:* Directly violates `ADR-0003` and `ADR-0004` (introduces distributed temporal coupling and loses durable replay/outbox guarantees).

## 3. Decision

Adopt **Option B** with strict architectural guardrails:

1. **Approved Scope of gRPC**:
   - **Allowed**: Internal synchronous read/snapshot queries and tightly bounded internal checks (`order-service -> catalog-service` `GetSkuSnapshots`, `order-service -> inventory-service` `CheckStockAvailability`, optional internal read queries).
   - **Prohibited**:
     - NEVER replace Kafka Async Sagas (`Order <-> Inventory <-> Promotion <-> Payment`) or Transactional Outbox/Inbox (`ADR-0003`, `ADR-0004`) with synchronous gRPC writes.
     - NEVER expose raw gRPC directly to browser clients (`React 19` SPA stays REST/JSON + SSE behind `.NET 10` YARP `api-gateway`).
2. **Contract Source of Truth (`contracts/proto/`)**:
   - Governed by `buf` (`buf.yaml` with `STANDARD` lint & `FILE` breaking-change rules; `buf.gen.yaml` for Java, C#, and Python).
   - Every RPC request/response lives under versioned packages (`commerce.<context>.v1`).
3. **Cross-Cutting Building Blocks (`commerce-common-grpc` / `Commerce.BuildingBlocks.Grpc` / `commerce-common[grpc]`)**:
   - Mandatory metadata keys: `x-correlation-id`, `authorization`, `x-error-code` trailer.
   - Bidirectional `DomainException` ↔ gRPC `Status` mapping aligned with [ADR-0012](ADR-0012-cross-language-exception-taxonomy-and-problem-details.md) and [`docs/error-contracts/error-codes.json`](../error-contracts/error-codes.json):
     - `ValidationException` ↔ `INVALID_ARGUMENT`
     - `NotFoundException` ↔ `NOT_FOUND`
     - `ConflictException` ↔ `ABORTED`
     - `DomainException` ↔ `FAILED_PRECONDITION`
     - `InfrastructureException` ↔ `UNAVAILABLE` (safe non-internal message; never leak stack traces)
   - Mandatory client-side deadlines (default `3s`) — unbounded internal RPCs are forbidden.
4. **Kubernetes On-Prem Load Balancing (`ADR-0009`)**:
   - Any multi-replica internal gRPC server MUST expose a Kubernetes Headless Service (`clusterIP: None`) paired with client-side `dns:///...` + `round_robin` load balancing (or an L7 gRPC-aware proxy). Relying on default L4 `kube-proxy` for multi-pod gRPC is prohibited.
5. **Deferred Open Decision (`OD-AI-01`)**:
   - How `ai-worker` (`src/workers/ai-worker`) synchronizes `catalog.product.events.v1` for RAG embeddings (internal HTTP/gRPC ingestion endpoint pushed by `catalog-service` vs. a strictly scoped read-only indexer) remains `OPEN` pending Human Architect decision. Rule 6 (Zero-Privilege AI Boundary) remains strictly enforced in the meantime.

## 4. Consequences & Trade-offs

- **Positive:**
  - Single Protobuf source of truth eliminates manual internal DTO duplication across Java 21, .NET 10, and Python 3.12+.
  - Built-in deadline propagation and uniform `x-error-code` / `x-correlation-id` metadata across languages.
- **Negative / Operational Cost:**
  - Adds `buf` / Protobuf codegen steps to developer machines and CI pipelines.
  - Requires Headless Service + `round_robin` testing during `M4+` Kubernetes deployment & chaos verification.

## 5. Rejected Alternatives

- **Option A (REST-only everywhere):** Deferred for internal hot-path SKU/inventory checks where binary typed contracts and deadline propagation reduce drift and serialization overhead.
- **Option C (gRPC-based Saga orchestration):** Rejected because synchronous multi-service write chains collapse under partial failure and violate `ADR-0003`/`ADR-0004`.
