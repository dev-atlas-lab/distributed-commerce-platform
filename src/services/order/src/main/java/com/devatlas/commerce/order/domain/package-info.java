/**
 * Pure Domain layer for Order Service (order entities, explicit status transition matrix, saga state rules).
 *
 * <p>Must have ZERO dependencies on Spring, JPA/JDBC, Kafka, Redis, or outer layers ({@code api},
 * {@code application}, {@code infrastructure}).
 */
package com.devatlas.commerce.order.domain;
