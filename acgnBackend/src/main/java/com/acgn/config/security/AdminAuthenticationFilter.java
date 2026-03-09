package com.acgn.config.security;

import com.acgn.util.JwtUtil;
import com.acgn.common.security.RoleAuthorities;
import com.acgn.service.security.AdminUserDetailsService;
import com.acgn.service.token.TokenStore;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
@RequiredArgsConstructor
public class AdminAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final AdminUserDetailsService adminUserDetailsService;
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
            String username = claims.getSubject();
            Integer role = claims.get("role", Integer.class);
            adminUserDetailsService.loadUserByUsername(username);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            username,
                            null,
                            RoleAuthorities.fromRoleInt(role)
                    );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (UsernameNotFoundException ex) {
            response.sendError(HttpStatus.FORBIDDEN.value(), ex.getMessage());
        } catch (Exception ex) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Token 无效");
        }
    }

    private boolean requiresAdmin(HttpServletRequest request, String uri) {
        return uri.startsWith("/admin/") || uri.startsWith("/api/admin/");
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
