package com.devatlas.commerce.common.cqrs;

/**
 * Handler for a CQRS write {@link Command} (ADR-0014).
 */
@FunctionalInterface
public interface CommandHandler<C extends Command<R>, R> {

    R handle(C command);
}
