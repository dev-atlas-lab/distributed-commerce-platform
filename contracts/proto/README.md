# Protobuf & gRPC Contracts (`contracts/proto/`)

This directory is the canonical source of truth for internal synchronous gRPC contracts governed by [`ADR-0013`](../../docs/adr/ADR-0013-internal-grpc-communication-and-protobuf-contracts.md).

## Hard Architectural Rules

1. **Internal Read / Snapshot Paths Only**: Use gRPC for low-latency internal queries (`order -> catalog`, `order -> inventory`). Never replace Kafka Async Sagas (`ADR-0003`, `ADR-0004`) with synchronous gRPC mutations.
2. **Never Expose Directly to Browsers**: The React 19 SPA communicates via REST/JSON and SSE through `.NET 10` YARP `api-gateway`.
3. **Kubernetes HTTP/2 Load Balancing**: Multi-pod gRPC services MUST use a Headless Service (`clusterIP: None`) with client-side `round_robin` DNS load balancing (or an L7 gRPC proxy), never default L4 `kube-proxy`.
4. **Cross-Language Metadata**: Propagate `x-correlation-id`, `authorization`, W3C `traceparent`, and map failures to `x-error-code` trailers using values from [`docs/error-contracts/error-codes.json`](../../docs/error-contracts/error-codes.json).

## Buf Tooling Commands

```bash
cd contracts/proto
buf lint
buf breaking --against '.git#branch=main,subdir=contracts/proto'
buf generate
```
