package com.devatlas.commerce.common.cqrs;

/**
 * Void-equivalent type for CQRS commands that do not return a payload (ADR-0014).
 */
public enum Unit {
    INSTANCE
}
