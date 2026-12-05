package com.thanhnh.smartinventory.inventory.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
public class IdempotencyService {

    public static final Duration TTL = Duration.ofHours(24);
    private static final String PREFIX = "idempotency:";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public IdempotencyService(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public <T> Optional<T> find(UUID warehouseId, String key, Class<T> type) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        String raw = redis.opsForValue().get(cacheKey(warehouseId, key));
        if (raw == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(raw, type));
        } catch (JsonProcessingException ex) {
            return Optional.empty();
        }
    }

    public void store(UUID warehouseId, String key, Object value) {
        if (key == null || key.isBlank()) {
            return;
        }
        try {
            redis.opsForValue().set(cacheKey(warehouseId, key), objectMapper.writeValueAsString(value), TTL);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to cache idempotent response", ex);
        }
    }

    private String cacheKey(UUID warehouseId, String key) {
        return PREFIX + warehouseId + ":" + key.trim();
    }
}
