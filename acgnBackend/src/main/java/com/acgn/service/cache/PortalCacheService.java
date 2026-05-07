package com.acgn.service.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
@Slf4j
public class PortalCacheService {

    private static final String NULL_SENTINEL = "__NULL__";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public <T> T getOrLoad(String key,
                           Duration ttl,
                           Duration negativeTtl,
                           TypeReference<T> typeReference,
                           Supplier<T> loader) {
        if (!StringUtils.hasText(key) || typeReference == null || loader == null) {
            return loader == null ? null : loader.get();
        }

        String rawCached = safeGet(key);
        if (rawCached != null) {
            if (NULL_SENTINEL.equals(rawCached)) {
                return null;
            }
            try {
                return objectMapper.readValue(rawCached, typeReference);
            } catch (Exception ex) {
                log.warn("Portal cache deserialize failed, key={}", key, ex);
                evict(key);
            }
        }

        T loaded = loader.get();
        if (loaded == null) {
            putNegative(key, negativeTtl);
            return null;
        }
        safeSetJson(key, loaded, ttl);
        return loaded;
    }

    public <T> T getOrLoad(String key,
                           Duration ttl,
                           Duration negativeTtl,
                           Class<T> type,
                           Supplier<T> loader) {
        if (!StringUtils.hasText(key) || type == null || loader == null) {
            return loader == null ? null : loader.get();
        }

        String rawCached = safeGet(key);
        if (rawCached != null) {
            if (NULL_SENTINEL.equals(rawCached)) {
                return null;
            }
            try {
                return objectMapper.readValue(rawCached, type);
            } catch (Exception ex) {
                log.warn("Portal cache deserialize failed, key={}", key, ex);
                evict(key);
            }
        }

        T loaded = loader.get();
        if (loaded == null) {
            putNegative(key, negativeTtl);
            return null;
        }
        safeSetJson(key, loaded, ttl);
        return loaded;
    }

    public void putNegative(String key, Duration ttl) {
        if (!StringUtils.hasText(key)) {
            return;
        }
        Duration effectiveTtl = safeTtl(ttl, Duration.ofSeconds(30));
        try {
            redisTemplate.opsForValue().set(key, NULL_SENTINEL, withJitter(effectiveTtl));
        } catch (Exception ex) {
            log.debug("Portal cache putNegative skipped, key={}", key, ex);
        }
    }

    public void evict(String... keys) {
        if (keys == null || keys.length == 0) {
            return;
        }
        List<String> validKeys = new ArrayList<>();
        for (String key : keys) {
            if (StringUtils.hasText(key)) {
                validKeys.add(key);
            }
        }
        if (validKeys.isEmpty()) {
            return;
        }
        try {
            redisTemplate.delete(validKeys);
        } catch (Exception ex) {
            log.debug("Portal cache evict skipped, keys={}", validKeys, ex);
        }
    }

    public void evictByPrefix(String prefix) {
        if (!StringUtils.hasText(prefix)) {
            return;
        }
        try {
            List<String> keys = scanKeys(prefix + "*");
            if (!keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception ex) {
            log.debug("Portal cache evictByPrefix skipped, prefix={}", prefix, ex);
        }
    }

    private String safeGet(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception ex) {
            log.debug("Portal cache get skipped, key={}", key, ex);
            return null;
        }
    }

    private void safeSetJson(String key, Object value, Duration ttl) {
        Duration effectiveTtl = safeTtl(ttl, Duration.ofSeconds(60));
        try {
            String raw = objectMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(key, raw, withJitter(effectiveTtl));
        } catch (Exception ex) {
            log.debug("Portal cache set skipped, key={}", key, ex);
        }
    }

    private Duration withJitter(Duration baseTtl) {
        long millis = Math.max(baseTtl.toMillis(), 1L);
        long jitter = (long) (millis * ThreadLocalRandom.current().nextDouble(0.2));
        return Duration.ofMillis(millis + jitter);
    }

    private Duration safeTtl(Duration ttl, Duration fallback) {
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            return fallback;
        }
        return ttl;
    }

    private List<String> scanKeys(String pattern) {
        List<String> keys = redisTemplate.execute(new RedisCallback<List<String>>() {
            @Override
            public List<String> doInRedis(RedisConnection connection) throws DataAccessException {
                if (connection == null) {
                    return Collections.emptyList();
                }
                List<String> result = new ArrayList<>();
                try (org.springframework.data.redis.core.Cursor<byte[]> cursor = connection.scan(
                        ScanOptions.scanOptions().match(pattern).count(500).build())) {
                    while (cursor.hasNext()) {
                        byte[] bytes = cursor.next();
                        result.add(new String(bytes, StandardCharsets.UTF_8));
                    }
                } catch (Exception ex) {
                    log.debug("Portal cache scan failed, pattern={}", pattern, ex);
                }
                return result;
            }
        });
        return keys == null ? Collections.emptyList() : keys;
    }
}
