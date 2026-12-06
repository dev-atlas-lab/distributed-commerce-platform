/**
 * Pure Domain layer for Payment Service (payment attempt entity, CH-02 transition rules, refund invariants).
 *
 * <p>Must have ZERO dependencies on Spring, JPA/JDBC, Kafka, Redis, or outer layers ({@code api},
 * {@code application}, {@code infrastructure}).
 */
package com.devatlas.commerce.payment.domain;
