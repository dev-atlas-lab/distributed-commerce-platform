/**
 * Pure Domain layer for Catalog Service (entities, status enums, and business rules; no tactical DDD ceremony).
 *
 * <p>Must have ZERO dependencies on Spring, JPA/JDBC, Kafka, Redis, or outer layers ({@code api},
 * {@code application}, {@code infrastructure}).
 */
package com.devatlas.commerce.catalog.domain;
