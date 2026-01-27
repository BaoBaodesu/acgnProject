package com.acgn.config.security;

import com.acgn.Utils.JwtUtil;
import com.acgn.entity.User;
import com.acgn.service.token.TokenStore;
import com.acgn.service.user.UserService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class AdminAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final UserService userService;
    private static final Pattern ADMIN_NOVEL_PATH = Pattern.compile(
            "^/novel/(page|save|update|chapter/update|\\d+/chapters|\\d+/chapters/reorder|\\d+/import)$");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (!requiresAdmin(request, uri)) {
            filterChain.doFilter(request, response);
            return;
        }
        String header = request.getHeader("Authorization");
        String token = extractToken(header);
        if (!StringUtils.hasText(token) || !tokenStore.isTokenValid(token)) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "未授权");
            return;
        }
        try {
            Claims claims = jwtUtil.parseToken(token);
            Integer uid = Integer.valueOf(claims.getSubject());
            User user = userService.getById(uid);
            if (user == null || user.getRole() == null || user.getRole() == 0) {
                response.sendError(HttpStatus.FORBIDDEN.value(), "无管理员权限");
                return;
            }
            List<GrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN"));
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(uid, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Token 无效");
        }
    }

    private boolean requiresAdmin(HttpServletRequest request, String uri) {
        if (!uri.startsWith("/novel")) {
            return false;
        }
        if (ADMIN_NOVEL_PATH.matcher(uri).matches()) {
            return true;
        }
        if ("DELETE".equalsIgnoreCase(request.getMethod()) && uri.matches("^/novel/\\d+$")) {
            return true;
        }
        return false;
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
