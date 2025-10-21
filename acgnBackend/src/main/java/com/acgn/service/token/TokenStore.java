package com.acgn.service.token;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenStore {

    private final Map<String, Long> tokenCache = new ConcurrentHashMap<>();

    public void storeToken(String token, long ttlMillis) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        tokenCache.put(token, System.currentTimeMillis() + ttlMillis);
    }

    public boolean isTokenValid(String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }
        Long expireAt = tokenCache.get(token);
        if (expireAt == null) {
            return false;
        }
        if (expireAt < System.currentTimeMillis()) {
            tokenCache.remove(token);
            return false;
        }
        return true;
    }

    public void removeToken(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        tokenCache.remove(token);
    }

    public void clearAll() {
        tokenCache.clear();
    }
}
