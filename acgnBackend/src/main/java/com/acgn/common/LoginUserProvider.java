package com.acgn.common;

import com.acgn.util.JwtUtil;
import com.acgn.service.token.TokenStore;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.servlet.http.HttpServletRequest;

@Component
@RequiredArgsConstructor
public class LoginUserProvider {

    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final HttpServletRequest request;

    public Long getCurrentUserId() {
        String header = request.getHeader("Authorization");
        String token = extractToken(header);
        if (!StringUtils.hasText(token) || !tokenStore.isTokenValid(token)) {
            throw new IllegalArgumentException("用户未登录或Token无效");
        }
        try {
            Claims claims = jwtUtil.parseToken(token);
            return Long.valueOf(claims.getSubject());
        } catch (Exception ex) {
            tokenStore.removeToken(token);
            throw new IllegalArgumentException("用户未登录或Token无效");
        }
    }

    public Long getCurrentUserIdOrNull() {
        try {
            return getCurrentUserId();
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 先尝试从 Header 取 token，若无则从 query 参数取（用于 EventSource 等无法带 Header 的场景）。
     */
    public Long getCurrentUserIdOrNullFromHeaderOrQuery(String queryTokenParamName) {
        Long fromHeader = getCurrentUserIdOrNull();
        if (fromHeader != null) {
            return fromHeader;
        }
        String queryToken = request.getParameter(queryTokenParamName);
        String token = StringUtils.hasText(queryToken) ? queryToken.trim() : null;
        if (!StringUtils.hasText(token) || !tokenStore.isTokenValid(token)) {
            return null;
        }
        try {
            Claims claims = jwtUtil.parseToken(token);
            return Long.valueOf(claims.getSubject());
        } catch (Exception ex) {
            tokenStore.removeToken(token);
            return null;
        }
    }

    public Long getLoginUserId() {
        return getCurrentUserId();
    }

    private String extractToken(String header) {
        if (!StringUtils.hasText(header)) {
            return null;
        }
        String raw = header.trim();
        if (raw.toLowerCase().startsWith("bearer ")) {
            return raw.substring(7);
        }
        return raw;
    }
}
