package com.acgn.config.security;

import com.acgn.Utils.JwtUtil;
import com.acgn.service.security.AdminUserDetailsService;
import com.acgn.service.token.TokenStore;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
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
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class AdminAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final AdminUserDetailsService adminUserDetailsService;
    private static final Pattern ADMIN_NOVEL_PATH = Pattern.compile(
            "^/novel/(page|save|update|chapter/update|\\d+/chapters|\\d+/chapters/reorder|\\d+/import|\\d+/weekly-schedule)$");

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
            UserDetails userDetails = adminUserDetailsService.loadUserByUsername(username);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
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
        if (uri.startsWith("/admin/")) {
            return true;
        }
        if (uri.startsWith("/novel")) {
            if (ADMIN_NOVEL_PATH.matcher(uri).matches()) {
                return true;
            }
            return "DELETE".equalsIgnoreCase(request.getMethod()) && uri.matches("^/novel/\\d+$");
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
