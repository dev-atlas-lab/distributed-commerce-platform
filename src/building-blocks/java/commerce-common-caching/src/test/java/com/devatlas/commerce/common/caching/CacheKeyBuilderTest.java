package com.devatlas.commerce.common.caching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class CacheKeyBuilderTest {

    @Test
    void shouldBuildKeyAndApplyBoundedJitter() {
        assertThat(CacheKeyBuilder.build("catalog", "sku", "IPHONE-16"))
                .isEqualTo("catalog:sku:IPHONE-16");
        assertThatThrownBy(() -> CacheKeyBuilder.build("catalog:bad", "sku", "1"))
                .isInstanceOf(IllegalArgumentException.class);

        Duration baseTtl = Duration.ofSeconds(100);
        assertThat(CacheKeyBuilder.applyJitter(baseTtl, 0.10d, 0.0d)).isEqualTo(Duration.ofSeconds(90));
        assertThat(CacheKeyBuilder.applyJitter(baseTtl, 0.10d, 1.0d)).isEqualTo(Duration.ofSeconds(110));
    }
}
