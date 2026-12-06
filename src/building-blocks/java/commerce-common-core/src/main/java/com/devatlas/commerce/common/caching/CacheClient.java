package com.devatlas.commerce.common.caching;

import java.time.Duration;
import java.util.Optional;

/**
 * Cache-aside abstraction over distributed cache (Redis 7.4) keeping Domain/Application driver-free.
 */
public interface CacheClient {

    <T> Optional<T> get(String key, Class<T> valueType);

    <T> void set(String key, T value, Duration ttl);

    void remove(String key);
}
