package com.acgn.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtil {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_SESSION_ID = "sid";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpiration;

    public String generateToken(String subject) {
        return generateToken(subject, null);
    }

    public String generateToken(String subject, Integer role) {
        return generateToken(subject, role, null, expiration);
    }

    public String generateAccessToken(String subject, Integer role, String sessionId) {
        return generateToken(subject, role, sessionId, expiration);
    }

    public String generateRefreshToken(String subject, Integer role, String sessionId) {
        return generateToken(subject, role, sessionId, refreshExpiration);
    }

    public String generateToken(String subject, Integer role, String sessionId, long ttlMillis) {
        Map<String, Object> claims = new HashMap<>();
        if (role != null) {
            claims.put(CLAIM_ROLE, role);
        }
        if (StringUtils.hasText(sessionId)) {
            claims.put(CLAIM_SESSION_ID, sessionId);
        }

        long safeTtl = Math.max(1L, ttlMillis);
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + safeTtl))
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser().setSigningKey(secret).parseClaimsJws(token).getBody();
    }

    public Integer getRole(Claims claims) {
        if (claims == null) {
            return null;
        }
        Object raw = claims.get(CLAIM_ROLE);
        if (raw instanceof Number) {
            return ((Number) raw).intValue();
        }
        if (raw instanceof String) {
            try {
                return Integer.valueOf((String) raw);
            } catch (NumberFormatException ignore) {
                return null;
            }
        }
        return null;
    }

    public String getSessionId(Claims claims) {
        if (claims == null) {
            return null;
        }
        Object raw = claims.get(CLAIM_SESSION_ID);
        return raw == null ? null : String.valueOf(raw);
    }

    public long getExpiration() {
        return expiration;
    }

    public long getRefreshExpiration() {
        return refreshExpiration;
    }
}
