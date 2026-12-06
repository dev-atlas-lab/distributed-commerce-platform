package com.devatlas.commerce.common.observability;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TelemetryConstantsTest {

    @Test
    void shouldRejectAuthAndFaultTargetBaggageKeys() {
        assertThat(TelemetryConstants.isAllowedBaggageKey("sub")).isFalse();
        assertThat(TelemetryConstants.isAllowedBaggageKey("roles")).isFalse();
        assertThat(TelemetryConstants.isAllowedBaggageKey("fault.target")).isFalse();
        assertThat(TelemetryConstants.isAllowedBaggageKey("tenant.tier")).isTrue();
    }
}
