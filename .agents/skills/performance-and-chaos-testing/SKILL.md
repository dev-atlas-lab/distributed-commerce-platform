---
name: performance-and-chaos-testing
description: >-
  Designs, writes, and evaluates k6 load tests, Flash Sale spike benchmarks,
  concurrency race tests, and chaos/failover experiments for
  distributed-commerce-platform. Use when benchmarking throughput/latency,
  verifying zero oversell under concurrency, or testing pod/broker/DB failure
  recovery.
---

# Performance & Chaos Testing

Follow [`docs/performance/PERFORMANCE_STRATEGY.md`](../../../docs/performance/PERFORMANCE_STRATEGY.md) and [`docs/architecture/TEST_STRATEGY.md`](../../../docs/architecture/TEST_STRATEGY.md).

## Standard Workload & Verification Suites

1. **Baseline Commerce Load**: Steady catalog reads, cart updates, and standard checkout flows (`p50`/`p95`/`p99` + error rate).
2. **Flash Sale Spike (`ADR-0005`)**: High-concurrency contention (target model: `100,000` virtual/ramped requests competing for `1,000` units) hitting Redis Lua gate + Kafka queue-leveling. Assert:
   - `sold_units + active_reservations <= campaign_cap` (oversell = `0`).
   - Duplicate claim / duplicate charge = `0`.
   - Losers rejected fast at Redis Lua edge without hammering PostgreSQL.
3. **Concurrency & Idempotency Race Verification**:
   - Parallel duplicate `POST` requests with identical `Idempotency-Key` (verify single execution + `RECONCILING` / cached replay).
   - Concurrent multi-SKU orders with reverse SKU order (verify zero PostgreSQL deadlocks under deterministic `sku_id` ordering).
4. **Chaos & Failover Verification (`CH-03`, `CH-04`)**:
   - Kill/restart outbox relay mid-batch -> verify generation-scoped `transactional.id` fencing and zero lost/corrupted events.
   - Inject out-of-order Kafka delivery -> verify `inbox_deferred_events` buffers cleanly without partition head-of-line blocking.
   - Document every remaining Single Point of Failure (SPOF).

## Mandatory Evidence Report Format

Every benchmark or chaos run committed or reported MUST record:
1. **Environment & Hardware Disclosure**: CPU cores, RAM, OS/WSL2/VM topology, Docker/K3s resource limits.
2. **Exact Reproducible Script & Command**: Committed under [`tests/performance/`](../../../tests/performance/) plus exact `k6 run ...` flags and seed parameters.
3. **Raw Observed Metrics**: `RPS`, `http_req_duration` (`p50`, `p95`, `p99`, `max`), HTTP status breakdown (`2xx`, `409`, `429`, `5xx`), and DB/Redis/Kafka/JVM/.NET saturation signals.
4. **Correctness Invariant Proof**: SQL query or script output proving `oversell == 0` and invariant integrity after the run.
5. **Before/After Comparison** (when optimizing a bottleneck).

## Honesty Guardrail

- NEVER invent, extrapolate, or estimate `k6` numbers.
- NEVER claim High Availability from manifest `replicas > 1` alone without running failure injection and reporting raw output.
- If `k6` or target services are unavailable locally, write the reproducible scripts, validate syntax if possible, and report execution status as `BLOCKED` with exact setup instructions.
