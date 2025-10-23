package com.acgn.security;

import com.acgn.Utils.JwtUtil;
import com.acgn.common.CustomResponse;
import com.acgn.service.token.TokenStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.annotation.Resource;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class AuthTokenFilter extends OncePerRequestFilter {

    @Resource
    private TokenStore tokenStore;

    @Resource
    private JwtUtil jwtUtil;

    // 接口放行名单（同时兼容 /api 与非 /api 前缀）
    private static final String[] API_WHITELIST = new String[]{
            "/user/login", "/api/user/login",
            "/user/admin/login", "/api/user/admin/login",
            "/user/register", "/api/user/register",
            "/user/sendEmailCode", "/api/user/sendEmailCode",
            "/user/loginByEmail", "/api/user/loginByEmail"
    };

    // 静态资源路径放行名单（目录前缀，需以 / 结尾）
    private static final String[] STATIC_WHITELIST = new String[]{
            "/avatar/", "/avatars/",
            "/cover/", "/covers/",
            "/upload/", "/uploads/",
            "/images/", "/static/", "/public/",
            "/videos/",          // 你的视频直链
            "/FileData/", "/filedata/" // 如果你开放整个 FileData
    };

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        // 预检请求放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;

        // 接口白名单
        for (String w : API_WHITELIST) {
            if (uri.startsWith(w)) return true;
        }

        // 静态资源白名单（含视频）
        for (String s : STATIC_WHITELIST) {
            if (uri.startsWith(s)) return true;
        }

        // 后缀白名单：图片/字体/脚本 + 视频/流媒体
        if (uri.matches(".*\\.(png|jpg|jpeg|gif|webp|svg|ico|css|js|map|woff2?|ttf"
                + "|mp4|webm|ogg|m3u8|ts|mpd|mov|mkv|avi)$")) {
            return true;
        }

        return false; // 其它路径需要鉴权
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {

        String header = req.getHeader("Authorization");
        String token = extractToken(header);

        if (!StringUtils.hasText(token) || !tokenStore.isTokenValid(token)) {
            writeUnauthorized(resp, "未登录或登录已过期");
            return;
        }

        try {
            Claims claims = jwtUtil.parseToken(token);
            // 主键可能是 Long/雪花，避免 Integer 溢出
            req.setAttribute("uid", Long.valueOf(claims.getSubject()));
        } catch (Exception e) {
            tokenStore.removeToken(token);
            writeUnauthorized(resp, "Token 无效");
            return;
        }

        chain.doFilter(req, resp);
    }

    private String extractToken(String headerToken) {
        if (!StringUtils.hasText(headerToken)) return null;
        return headerToken.startsWith("Bearer ") ? headerToken.substring(7) : headerToken;
    }

    private void writeUnauthorized(HttpServletResponse resp, String msg) throws IOException {
        resp.setStatus(HttpStatus.UNAUTHORIZED.value());
        resp.setContentType("application/json;charset=UTF-8");
        String body = new ObjectMapper().writeValueAsString(CustomResponse.error(msg));
        resp.getWriter().write(body);
    }
}
