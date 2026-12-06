# M1.3.1 — Catalog `Product` Clean Architecture + CQRS Implementation Brief

- **Milestone:** `M1.3.1 — Catalog Product Domain & CQRS Design`
- **Service:** Catalog Service (`src/services/catalog`, package `com.devatlas.commerce.catalog`)
- **Architecture Style:** **Clean Architecture + CQRS (No Tactical DDD — [`ADR-0014`](../../adr/ADR-0014-clean-architecture-and-cqrs-without-tactical-ddd.md))**
- **Language & Runtime:** Java 21 LTS
- **Status:** `ACCEPTED_FOR_HUMAN_IMPLEMENTATION` (Migrated from tactical DDD to Clean Architecture + CQRS per `ADR-0014`; retains all `M1.3.1` business invariants `OQ-CAT-001`–`OQ-CAT-004`)

---

## 1. Purpose, Scope & Layer Ownership

This brief defines the **Catalog `Product`** implementation in **Clean Architecture + CQRS** without tactical DDD ceremony:
- **No wrapper Value Objects** for primitive IDs or strings (`UUID` for `id`/`categoryId`/`skuId`/`mediaId`, `String` for `slug`/`skuCode`, `Map<String, String>` for attributes). Only `Money(BigDecimal amount, CurrencyCode currency)` stays a compound value object because it enforces monetary precision and currency scale invariants.
- **No `AggregateRoot` base class and no in-memory `DomainEvent` / `pullDomainEvents()` queue**.
- **Explicit CQRS inside `application/`**:
  - `application/commands/`: Write handlers mutate pure domain entities, track monotonic `version` (`>= 1`) when state actually changes, persist via write ports, and enqueue integration events directly via `OutboxWriter` (`commerce-common-core`) inside the same local transaction (`ADR-0003`, `CH-04`).
  - `application/queries/`: Read-only handlers bypass write entities and return lean DTO projections (`ProductView`, `ProductSummaryView`) via `ProductReadRepository` / search / cache ports (`ADR-0007`, `ADR-0013`).

### 1.1 Architectural Layer Ownership

| Layer | Package | Owned Responsibilities |
| :--- | :--- | :--- |
| **Domain** | `com.devatlas.commerce.catalog.domain` | Pure `Product`, `ProductVariant`, `ProductMedia` entities, `ProductStatus`/`VariantStatus`/`CurrencyCode` enums, `Money`, `ProductRules`, and business state transitions. **Zero Spring, JPA, Kafka, Redis, or repository ports.** |
| **Application (`ports`)** | `com.devatlas.commerce.catalog.application.ports` | `ProductWriteRepository`, `ProductReadRepository`, `ProductSearchPort` outbound interfaces (plus shared `OutboxWriter` & `CacheClient` from `commerce-common-core`). |
| **Application (`commands`)** | `com.devatlas.commerce.catalog.application.commands` | Write `Command` records & `CommandHandler`s (`CreateProduct`, `UpdateProduct`, `AddVariant`, `UpdateVariantPrice`, `ActivateProduct`, `ArchiveProduct`). |
| **Application (`queries`)** | `com.devatlas.commerce.catalog.application.queries` | Read-only `Query` records, DTO views (`ProductView`, `ProductSummaryView`), and `QueryHandler`s (`GetProductById`, `SearchProducts`). **Never mutates state or imports `application.commands`.** |
| **Infrastructure** | `com.devatlas.commerce.catalog.infrastructure` | PostgreSQL write/read adapters, FTS search adapter, Redis cache-aside, Outbox writer, MinIO adapter, and `CatalogQueryService` gRPC server (`ADR-0013`). |
| **API** | `com.devatlas.commerce.catalog.api` | REST controllers dispatching strictly to `CommandHandler` or `QueryHandler`. |

---

## 2. Clean Architecture & CQRS Boundaries (`ArchitectureBoundaryTest`)

`ArchitectureBoundaryTest.java` automatically enforces:
1. `com.devatlas.commerce.catalog.domain` has **zero** imports from `org.springframework.*`, `jakarta.persistence.*`, `jakarta.servlet.*`, `org.apache.kafka.*`, `.api.`, `.application.`, or `.infrastructure.`.
2. `com.devatlas.commerce.catalog.application` has **zero** imports from `.api.` or `.infrastructure.`.
3. `com.devatlas.commerce.catalog.application.queries` has **zero** imports from `.application.commands.`.

---

## 3. Business Invariants & Traceability (Preserved Unchanged)

| Source / Rule ID | Requirement / Invariant | Enforcement |
| :--- | :--- | :--- |
| **`FR-CAT-001` / `CH-04`** | Track monotonic `version >= 1L`; increment by `+1L` **only when state actually changes**. | Entity mutation methods return `boolean changed` (or check state diff before bumping `version`). Command Handler calls `OutboxWriter.enqueue(...)` with `ProductUpserted.v1` **only when `changed == true`**. |
| **`FR-CAT-002` / `FR-CAT-003`** | Cache-aside `GET /api/v1/products/{id}` and PostgreSQL FTS search (`ADR-0007`). | Handled cleanly via `application/queries` + `ProductReadRepository` / `ProductSearchPort` returning read DTOs without loading write entities. |
| **`INV-PRD-1` / `OQ-CAT-003`** | Every `ACTIVE` `Product` must have $\ge 1$ `ACTIVE` `ProductVariant`. | Enforced in `Product.activate(...)` and `Product.deactivateVariant(...)` (`DomainException(ErrorCode.PRODUCT_REQUIRES_ACTIVE_VARIANT, ...)` — never auto-reverts to `DRAFT`). |
| **`INV-PRD-2a`** | Within-product `skuCode` uniqueness. | `Product` rejects duplicate `skuCode` across its own variants (`ConflictException(ErrorCode.DUPLICATE_SKU_CODE, ...)`). Cross-product global uniqueness is enforced in `application.commands` + PostgreSQL `UNIQUE (sku_code)`. |
| **`INV-PRD-2b`** | `skuCode` is immutable once published (`everPublished == true`). | `Product.updateVariantSkuCode(...)` throws `DomainException(ErrorCode.IMMUTABLE_SKU_CODE, ...)`. |
| **`INV-PRD-3` / `OQ-CAT-002`** | `Money.amount > 0` (`USD` scale $\le 2$, `VND` scale $\le 0$); all variants in one `Product` share one `CurrencyCode`. | `Money` record constructor throws `ValidationException(ErrorCode.INVALID_MONEY_AMOUNT, ...)`; `Product` throws `DomainException(ErrorCode.INCONSISTENT_VARIANT_CURRENCY, ...)` on mismatch. |
| **`OQ-CAT-001` (`VAL-PRD-8`)** | `ARCHIVED` is strictly terminal (no unarchive). | Any mutating method on `ARCHIVED` throws `DomainException(ErrorCode.PRODUCT_ARCHIVED, ...)`. |
| **`OQ-CAT-004`** | Idempotent no-op on unchanged price/details. | Updating variant price with equivalent `Money` (e.g. `199.90` vs `199.9` USD) or identical details returns `false` (no `version` increment, no `updatedAt` mutation, no Outbox message). |

---

## 4. Clean Entity & CQRS Design (`No DDD`)

### 4.1 Domain Package (`com.devatlas.commerce.catalog.domain.product`)

```text
src/services/catalog/src/main/java/com/devatlas/commerce/catalog/domain/
├── package-info.java
└── product/
    ├── Product.java            # Plain domain entity (id: UUID, categoryId: UUID, slug: String, version: long, variants, media)
    ├── ProductVariant.java     # Plain entity (skuId: UUID, skuCode: String, attributes: Map<String, String>, basePrice: Money, status)
    ├── ProductMedia.java       # Plain record (mediaId: UUID, objectKey: String, displayOrder: int, primary: boolean)
    ├── Money.java              # Compound value record (BigDecimal amount, CurrencyCode currency)
    ├── CurrencyCode.java       # Enum (USD(2), VND(0))
    ├── ProductStatus.java      # Enum (DRAFT, ACTIVE, ARCHIVED)
    ├── VariantStatus.java      # Enum (ACTIVE, INACTIVE)
    └── ProductRules.java       # Static validation helpers (UUID, name 2..255, brand 1..128, slug regex, skuCode regex, media list)
```

- **State Mutation Pattern (Return `boolean` instead of `pullDomainEvents()`)**:
  - `public static Product createDraft(UUID id, UUID categoryId, String name, String slug, String brand, String description, Map<String, String> attributes, Instant now)` -> sets `status = DRAFT`, `everPublished = false`, `version = 1L`.
  - `public boolean updateDetails(...)`, `public boolean addVariant(...)`, `public boolean updateVariantPrice(UUID skuId, Money newPrice, Instant now)`, `public boolean activate(Instant now)`, `public boolean archive(Instant now)` -> return `true` only if state transitioned (`version++`, `updatedAt = now`); return `false` on idempotent no-op.

### 4.2 Validation Rules (`ProductRules`)

| Rule ID | Target | Rule | Exception (`ADR-0012` / `commerce-common-core`) |
| :--- | :--- | :--- | :--- |
| **`VAL-PRD-1`** | `UUID` IDs | Non-null `id`, `categoryId`, `skuId`, `mediaId`. | `ValidationException(ErrorCode.INVALID_DOMAIN_IDENTIFIER, ...)` |
| **`VAL-PRD-2`** | `name` | Trimmed, length `2..255`. | `ValidationException(ErrorCode.INVALID_PRODUCT_NAME, ...)` |
| **`VAL-PRD-3`** | `brand` | Trimmed, length `1..128`. | `ValidationException(ErrorCode.INVALID_PRODUCT_BRAND, ...)` |
| **`VAL-PRD-4`** | `slug` | Matches `^[a-z0-9]+(-[a-z0-9]+)*$`, length `2..128`. | `ValidationException(ErrorCode.INVALID_SLUG, ...)` |
| **`VAL-PRD-5`** | `skuCode` | Trimmed uppercase matching `^[A-Z0-9][A-Z0-9_-]{2,63}$`. | `ValidationException(ErrorCode.INVALID_SKU_CODE, ...)` |
| **`VAL-PRD-6`** | `media` | Non-empty media has **exactly one** `primary == true`, unique `mediaId` & `objectKey`, `displayOrder >= 0`. | `ValidationException(ErrorCode.INVALID_PRODUCT_MEDIA, ...)` |
| **`VAL-PRD-7`** | `version` | `reconstitute(...)` requires `version >= 1L`. | `DomainException(ErrorCode.INVALID_AGGREGATE_VERSION, ...)` |

### 4.3 CQRS Application Package (`com.devatlas.commerce.catalog.application`)

```text
src/services/catalog/src/main/java/com/devatlas/commerce/catalog/application/
├── package-info.java
├── ports/
│   ├── package-info.java
│   ├── ProductWriteRepository.java    # Optional<Product> findById(UUID), boolean existsBySkuCode(String, UUID excludeProductId), void save(Product)
│   ├── ProductReadRepository.java     # Optional<ProductView> findViewById(UUID), List<SkuSnapshotView> findSnapshotsBySkuIds(List<UUID>)
│   └── ProductSearchPort.java         # PagedResult<ProductSummaryView> search(...)
├── commands/
│   ├── package-info.java
│   ├── CreateProductCommand.java      # implements Command<UUID>
│   ├── CreateProductHandler.java      # implements CommandHandler<CreateProductCommand, UUID> (saves Product + calls OutboxWriter)
│   ├── UpdateVariantPriceCommand.java # implements Command<Unit>
│   ├── UpdateVariantPriceHandler.java # calls product.updateVariantPrice(...); writes Outbox ONLY if changed == true
│   └── ... (ActivateProduct, ArchiveProduct, AddVariant)
└── queries/
    ├── package-info.java
    ├── ProductView.java               # Flat read DTO for GET /api/v1/products/{id} & gRPC GetSkuSnapshots
    ├── ProductSummaryView.java        # Lean read DTO for search listings
    ├── GetProductByIdQuery.java       # implements Query<ProductView>
    ├── GetProductByIdHandler.java     # implements QueryHandler<GetProductByIdQuery, ProductView> (Cache-Aside -> ReadRepo)
    └── SearchProductsQuery.java / SearchProductsHandler.java
```

---

## 5. Unit Test Matrix (`UT-PRD-001`–`UT-PRD-022` + CQRS Handler Tests)

All domain unit tests live under `src/services/catalog/src/test/java/com/devatlas/commerce/catalog/domain/` and run with pure **JUnit 5 + AssertJ** (zero Spring context):

| Test ID | Target | Scenario | Expected Outcome |
| :--- | :--- | :--- | :--- |
| **`UT-PRD-001`..`003`** | `Money` | Valid `USD`/`VND`, scale normalization (`199.9` == `199.90`), reject `<= 0` or excess scale | Valid passes; invalid throws `ValidationException(INVALID_MONEY_AMOUNT)`. |
| **`UT-PRD-004`..`006`** | `ProductRules` | Valid/invalid `skuCode`, `slug`, `name`, `brand`, null UUID | Normalizes `skuCode` uppercase; rejects invalid formats with `ValidationException`. |
| **`UT-PRD-007`..`008`** | `Product` | `createDraft(...)` & `reconstitute(...)` | `createDraft` initializes `status=DRAFT`, `version=1L`; `reconstitute` preserves `version` and rejects `< 1L`. |
| **`UT-PRD-009`..`010`** | `Product` | `addVariant(...)` & duplicate `skuCode` (`INV-PRD-2a`) | Valid variant increments `version`; duplicate throws `ConflictException(DUPLICATE_SKU_CODE)` without bumping `version`. |
| **`UT-PRD-011`..`015`** | `Product` | `activate(...)` & `deactivateVariant(...)` (`INV-PRD-1`, `OQ-CAT-003`) | Rejects activating without `ACTIVE` variant; forbids deactivating last `ACTIVE` variant on `ACTIVE` product without reverting to `DRAFT`. |
| **`UT-PRD-016`..`017`** | `Product` | Post-publication `skuCode` immutability (`INV-PRD-2b`) & price updates | Changing `skuCode` after `everPublished` throws `DomainException(IMMUTABLE_SKU_CODE)`; price change bumps `version`. |
| **`UT-PRD-018`..`020`** | `Product` | Media primary invariant (`VAL-PRD-6`), `ARCHIVED` terminal (`OQ-CAT-001`), unmodifiable collections | Rejects 0 or 2 primary media; `ARCHIVED` rejects all mutations (`PRODUCT_ARCHIVED`); collections throw `UnsupportedOperationException`. |
| **`UT-PRD-021`..`022`** | `Product` | Single-currency uniformity (`OQ-CAT-002`) & idempotent no-op (`OQ-CAT-004`) | Currency mismatch throws `INCONSISTENT_VARIANT_CURRENCY`; unchanged `Money` returns `false`, `version` and `updatedAt` unchanged. |
| **`UT-CAT-CQRS-001`..`002`** | `commands/` & `queries/` | Command handler Outbox enqueue & Query handler read-only separation | Command handler skips `OutboxWriter.enqueue(...)` when entity mutation returns `false`; Query handler reads directly from `ProductReadRepository` without touching `ProductWriteRepository`. |

---

## 6. Definition of Done (`DoD`)

- [ ] Pure entities, enums, `Money`, and `ProductRules` implemented under `com.devatlas.commerce.catalog.domain` (zero Spring/JPA/Kafka/Redis, zero tactical DDD wrapper Value Objects or `pullDomainEvents()`).
- [ ] CQRS `commands/`, `queries/`, and `ports/` implemented cleanly in `com.devatlas.commerce.catalog.application` (using `Command`/`CommandHandler`/`Query`/`QueryHandler`/`OutboxWriter` from `commerce-common-core`).
- [ ] All unit tests pass (`mvn -B test -pl src/services/catalog`) and `ArchitectureBoundaryTest` passes (`mvn -B test -pl tests/architecture`), verifying both `domain` purity and `queries` != `commands` separation.
