package com.devatlas.commerce.common.cqrs;

/**
 * Handler for a read-only CQRS {@link Query} (ADR-0014).
 */
@FunctionalInterface
public interface QueryHandler<Q extends Query<R>, R> {

    R handle(Q query);
}
