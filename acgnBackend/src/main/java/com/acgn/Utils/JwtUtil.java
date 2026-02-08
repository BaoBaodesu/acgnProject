package com.acgn.Utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

// 在 JwtUtil 中把 secretKey 实际使用值变为 baseSecret + bootNonce
@Component
public class JwtUtil {
    @Value("${jwt.secret}")
    private String baseSecret;
    @Value("${jwt.expiration}")
    private long expiration;
    // 每次应用启动随机生成一次
    private final String bootNonce = java.util.UUID.randomUUID().toString();

    private String secret() {
        return baseSecret + ":" + bootNonce;
    }

    public String generateToken(String subject) {
        return generateToken(subject, null);
    }

    public String generateToken(String subject, Integer role) {
        Map<String, Object> claims = new HashMap<>();
        if (role != null) {
            claims.put("role", role);
        }
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(SignatureAlgorithm.HS256, secret())
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser().setSigningKey(secret()).parseClaimsJws(token).getBody();
    }

    public long getExpiration() { return expiration; }
}
