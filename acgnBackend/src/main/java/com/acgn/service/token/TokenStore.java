package com.acgn.service.token;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenStore {

    private static final String ACCESS_PREFIX = "auth:access:";
    private static final String REFRESH_PREFIX = "auth:refresh:";
    private static final String SESSION_PREFIX = "auth:session:";

    private final StringRedisTemplate redisTemplate;

    public void storeToken(String token, long ttlMillis) {
        storeAccessToken(token, ttlMillis, null);
    }

    public void storeAccessToken(String token, long ttlMillis, String sessionId) {
        storeByType(TokenType.ACCESS, token, ttlMillis, sessionId);
    }

    public void storeRefreshToken(String token, long ttlMillis, String sessionId) {
        storeByType(TokenType.REFRESH, token, ttlMillis, sessionId);
    }

    public boolean isTokenValid(String token) {
        return isAccessTokenValid(token);
    }

    public boolean isAccessTokenValid(String token) {
        return existsByType(TokenType.ACCESS, token);
    }

    public boolean isRefreshTokenValid(String token) {
        return existsByType(TokenType.REFRESH, token);
    }

    public String getSessionIdFromAccessToken(String token) {
        return getSessionIdByType(TokenType.ACCESS, token);
    }

    public String getSessionIdFromRefreshToken(String token) {
        return getSessionIdByType(TokenType.REFRESH, token);
    }

    public void removeToken(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        removeByType(TokenType.ACCESS, token);
        removeByType(TokenType.REFRESH, token);
    }

    public void removeSession(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            return;
        }

        String accessPtrKey = sessionPointerKey(sessionId, TokenType.ACCESS);
        String refreshPtrKey = sessionPointerKey(sessionId, TokenType.REFRESH);
        try {
            String accessToken = redisTemplate.opsForValue().get(accessPtrKey);
            String refreshToken = redisTemplate.opsForValue().get(refreshPtrKey);

            if (StringUtils.hasText(accessToken)) {
                redisTemplate.delete(tokenKey(TokenType.ACCESS, accessToken));
            }
            if (StringUtils.hasText(refreshToken)) {
                redisTemplate.delete(tokenKey(TokenType.REFRESH, refreshToken));
            }
            redisTemplate.delete(accessPtrKey);
            redisTemplate.delete(refreshPtrKey);
        } catch (DataAccessException ex) {
            log.warn("Failed to remove session {} from Redis", sessionId, ex);
        }
    }

    public void clearAll() {
        // Not used in production path. Keep method for backward compatibility.
    }

    private void storeByType(TokenType type, String token, long ttlMillis, String sessionId) {
        if (!StringUtils.hasText(token)) {
            return;
        }

        long safeTtl = Math.max(1L, ttlMillis);
        String key = tokenKey(type, token);
        String sid = StringUtils.hasText(sessionId) ? sessionId.trim() : "";

        try {
            if (StringUtils.hasText(sid)) {
                String ptrKey = sessionPointerKey(sid, type);
                String oldToken = redisTemplate.opsForValue().get(ptrKey);
                if (StringUtils.hasText(oldToken) && !oldToken.equals(token)) {
                    redisTemplate.delete(tokenKey(type, oldToken));
                }
                redisTemplate.opsForValue().set(ptrKey, token, safeTtl, TimeUnit.MILLISECONDS);
            }
            redisTemplate.opsForValue().set(key, sid, safeTtl, TimeUnit.MILLISECONDS);
        } catch (DataAccessException ex) {
            log.warn("Failed to store {} token in Redis", type.name(), ex);
        }
    }

    private boolean existsByType(TokenType type, String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }
        try {
            Boolean exists = redisTemplate.hasKey(tokenKey(type, token));
            return Boolean.TRUE.equals(exists);
        } catch (DataAccessException ex) {
            log.warn("Failed to check {} token in Redis", type.name(), ex);
            return false;
        }
    }

    private String getSessionIdByType(TokenType type, String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        try {
            String sid = redisTemplate.opsForValue().get(tokenKey(type, token));
            return StringUtils.hasText(sid) ? sid : null;
        } catch (DataAccessException ex) {
            log.warn("Failed to read {} token session from Redis", type.name(), ex);
            return null;
        }
    }

    private void removeByType(TokenType type, String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        try {
            String sid = redisTemplate.opsForValue().get(tokenKey(type, token));
            redisTemplate.delete(tokenKey(type, token));
            if (StringUtils.hasText(sid)) {
                String ptrKey = sessionPointerKey(sid, type);
                String ptrVal = redisTemplate.opsForValue().get(ptrKey);
                if (token.equals(ptrVal)) {
                    redisTemplate.delete(ptrKey);
                }
            }
        } catch (DataAccessException ex) {
            log.warn("Failed to remove {} token from Redis", type.name(), ex);
        }
    }

    private String tokenKey(TokenType type, String token) {
        return type.prefix + sha256(token);
    }

    private String sessionPointerKey(String sessionId, TokenType type) {
        return SESSION_PREFIX + sessionId + ":" + type.pointerName;
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String hex = Integer.toHexString(b & 0xff);
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not supported", e);
        }
    }

    private enum TokenType {
        ACCESS(ACCESS_PREFIX, "access"),
        REFRESH(REFRESH_PREFIX, "refresh");

        private final String prefix;
        private final String pointerName;

        TokenType(String prefix, String pointerName) {
            this.prefix = prefix;
            this.pointerName = pointerName;
        }
    }
}
