package com.devatlas.commerce.common.idempotency;

/**
 * Lifecycle states for CH-03 fenced two-class HTTP idempotency ({@code idempotency_records}).
 */
public enum IdempotencyStatus {
    STARTED,
    RECONCILING,
    COMPLETED_SUCCESS,
    COMPLETED_RETRYABLE_ERROR,
    COMPLETED_TERMINAL_ERROR,
    MANUAL_INTERVENTION_REQUIRED
}
