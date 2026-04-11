package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.config.RedisConfig;
import com.acgn.entity.User;
import com.acgn.service.email.SendEmailService;
import com.acgn.service.token.TokenStore;
import com.acgn.service.user.UserAccountService;
import com.acgn.service.user.UserService;
import com.acgn.util.JwtUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/user")
public class UserAccountController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserAccountService userAccountService;

    @Autowired
    private SendEmailService sendEmailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RedisConfig redisConfig;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenStore tokenStore;

    @Autowired
    private LoginUserProvider loginUserProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @PostMapping("/login")
    public CustomResponse<?> login(@RequestBody Map<String, String> map) {
        String username = map.get("username");
        String password = map.get("password");

        User user = userAccountService.getByUsername(username);
        if (user == null) {
            return CustomResponse.error("User not found");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            return CustomResponse.error("Invalid password");
        }

        user.setLastLoginTime(new Date());
        userAccountService.updateById(user);

        return CustomResponse.success("Login success", buildAuthPayload(user));
    }

    @PostMapping("/sendEmailCode")
    public CustomResponse<?> sendEmailCode(@RequestBody Map<String, String> map) {
        String email = map.get("email");
        String type = map.get("type");
        Integer role = map.get("role") != null ? Integer.valueOf(map.get("role")) : 0;

        if (!StringUtils.hasText(email)) {
            return CustomResponse.error("Email is required");
        }
        email = email.trim().toLowerCase();

        if ("login".equalsIgnoreCase(type)) {
            User exist = userAccountService.getByMail(email);
            if (exist == null) {
                return CustomResponse.error("Email is not registered");
            }
        }

        if ("register".equalsIgnoreCase(type)) {
            User exist = userService.getByEmailAndRole(email, role);
            if (exist != null) {
                return CustomResponse.error("Email already exists under the current role");
            }
        }

        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        redisConfig.saveCode(email, code);

        try {
            sendEmailService.sendSimpleEmail(email, "Login verification code", "Your code is: " + code + " (valid for 5 minutes)");
        } catch (Exception e) {
            log.error("Failed to send verification email", e);
            return CustomResponse.error("Failed to send verification code");
        }

        return CustomResponse.success("Verification code sent", null);
    }

    @PostMapping("/loginByEmail")
    public CustomResponse<?> loginByEmail(@RequestBody Map<String, String> map) {
        String email = map.get("email");
        String code = map.get("code");

        String savedCode = redisConfig.getCode(email);
        if (savedCode == null || !savedCode.equals(code)) {
            return CustomResponse.error("Invalid or expired verification code");
        }
        redisConfig.removeCode(email);

        User user = userAccountService.getByMail(email);
        if (user == null) {
            return CustomResponse.error("User not found");
        }

        return CustomResponse.success("Login success", buildAuthPayload(user));
    }

    @PostMapping("/register")
    public CustomResponse<?> register(@RequestBody Map<String, String> map) {
        String username = map.get("username");
        String password = map.get("password");
        String confirmedPassword = map.get("confirmedPassword");
        String email = map.get("email");
        String code = map.get("code");
        Integer role = map.get("role") != null ? Integer.valueOf(map.get("role")) : 0;

        if (!StringUtils.hasText(password) || !password.equals(confirmedPassword)) {
            return CustomResponse.error("Passwords do not match");
        }

        String savedCode = redisConfig.getCode(email);
        if (savedCode == null || !savedCode.equals(code)) {
            return CustomResponse.error("Invalid or expired verification code");
        }
        redisConfig.removeCode(email);

        User existByEmail = userService.getByEmailAndRole(email, role);
        if (existByEmail != null) {
            return CustomResponse.error("Email already exists under the current role");
        }

        return userAccountService.register(username, password, confirmedPassword, email, role);
    }

    @PostMapping("/admin/login")
    public CustomResponse<?> adminLogin(@RequestBody Map<String, String> map) {
        String username = map.get("username");
        String password = map.get("password");

        User admin = userAccountService.getByUsername(username);
        if (admin == null || !passwordEncoder.matches(password, admin.getPassword())) {
            return CustomResponse.error("Invalid username or password");
        }
        if (admin.getRole() != 1 && admin.getRole() != 2) {
            return CustomResponse.error("Admin permission required");
        }

        return CustomResponse.success("Admin login success", buildAuthPayload(admin));
    }

    @GetMapping("/info")
    public CustomResponse<?> getUserInfo(@RequestHeader(value = "Authorization", required = false) String token) {
        String rawToken = extractToken(token);
        if (!StringUtils.hasText(rawToken) || !tokenStore.isTokenValid(rawToken)) {
            return CustomResponse.error(401, "Token invalid or expired");
        }
        try {
            Claims claims = jwtUtil.parseToken(rawToken);
            Integer uid = Integer.valueOf(claims.getSubject());
            User user = userAccountService.getById(uid);
            if (user == null) {
                return CustomResponse.error("User not found");
            }
            return CustomResponse.success("OK", user);
        } catch (Exception e) {
            tokenStore.removeToken(rawToken);
            return CustomResponse.error(401, "Token invalid or expired");
        }
    }

    @GetMapping("/{uid}")
    public CustomResponse<?> getUserById(@PathVariable Integer uid) {
        User user = userService.getById(uid);
        if (user == null) {
            return CustomResponse.error("User not found");
        }
        return CustomResponse.success("OK", user);
    }

    @GetMapping("/getByEmail")
    public CustomResponse<?> getByEmail(@RequestParam String email) {
        if (!StringUtils.hasText(email)) {
            return CustomResponse.error("Email is required");
        }
        email = email.trim().toLowerCase();

        User user = userAccountService.getByMail(email);
        if (user == null) {
            return CustomResponse.error("User not found");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("uid", user.getUid());
        data.put("username", user.getUsername());
        data.put("email", user.getEmail());
        return CustomResponse.success("OK", data);
    }

    @PostMapping("/resetPassword")
    public CustomResponse<?> resetPassword(@RequestBody Map<String, String> map) {
        String email = map.get("email");
        String code = map.get("code");
        String newPassword = map.get("newPassword");

        if (!StringUtils.hasText(email) || !StringUtils.hasText(newPassword)) {
            return CustomResponse.error("Missing required parameters");
        }
        email = email.trim().toLowerCase();

        User user = userAccountService.getByMail(email);
        if (user == null) {
            return CustomResponse.error("User not found");
        }

        String savedCode = redisConfig.getCode(email);
        if (savedCode == null || !savedCode.equals(code)) {
            return CustomResponse.error("Invalid or expired verification code");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userAccountService.updateById(user);
        redisConfig.removeCode(email);

        return CustomResponse.success("Password reset complete");
    }

    @PostMapping("/changePassword")
    public CustomResponse<?> changePassword(@RequestHeader("Authorization") String token,
                                            @RequestBody Map<String, String> map) {
        String newPassword = map.get("newPassword");
        if (!StringUtils.hasText(newPassword)) {
            return CustomResponse.error("New password is required");
        }

        String rawToken = extractToken(token);
        if (!tokenStore.isTokenValid(rawToken)) {
            return CustomResponse.error(401, "Token invalid or expired");
        }

        try {
            Claims claims = jwtUtil.parseToken(rawToken);
            Integer uid = Integer.valueOf(claims.getSubject());

            User user = userAccountService.getById(uid);
            if (user == null) {
                return CustomResponse.error("User not found");
            }

            user.setPassword(passwordEncoder.encode(newPassword));
            userAccountService.updateById(user);
            return CustomResponse.success("Password reset complete");
        } catch (Exception e) {
            tokenStore.removeToken(rawToken);
            return CustomResponse.error(401, "Token invalid or expired");
        }
    }

    @PostMapping("/logout")
    public CustomResponse<?> logout(@RequestHeader("Authorization") String token) {
        String rawToken = extractToken(token);
        String sessionId = resolveSessionId(rawToken);
        if (StringUtils.hasText(sessionId)) {
            tokenStore.removeSession(sessionId);
        } else {
            tokenStore.removeToken(rawToken);
        }
        return CustomResponse.success("Logout success");
    }

    @PostMapping("/refresh")
    public CustomResponse<?> refresh(@RequestBody Map<String, String> payload) {
        String refreshToken = payload == null ? null : extractToken(payload.get("refreshToken"));
        if (!StringUtils.hasText(refreshToken) || !tokenStore.isRefreshTokenValid(refreshToken)) {
            return CustomResponse.error(401, "Refresh token invalid or expired");
        }

        try {
            Claims claims = jwtUtil.parseToken(refreshToken);
            String uid = claims.getSubject();
            if (!StringUtils.hasText(uid)) {
                tokenStore.removeToken(refreshToken);
                return CustomResponse.error(401, "Refresh token invalid or expired");
            }

            String sessionId = jwtUtil.getSessionId(claims);
            if (!StringUtils.hasText(sessionId)) {
                sessionId = tokenStore.getSessionIdFromRefreshToken(refreshToken);
            }
            if (!StringUtils.hasText(sessionId)) {
                tokenStore.removeToken(refreshToken);
                return CustomResponse.error(401, "Refresh token invalid or expired");
            }

            Integer role = jwtUtil.getRole(claims);
            if (role == null) {
                User user = userAccountService.getById(Integer.valueOf(uid));
                if (user == null) {
                    tokenStore.removeSession(sessionId);
                    return CustomResponse.error(401, "Refresh token invalid or expired");
                }
                role = user.getRole();
            }

            String accessToken = jwtUtil.generateAccessToken(uid, role, sessionId);
            String nextRefreshToken = jwtUtil.generateRefreshToken(uid, role, sessionId);
            tokenStore.storeAccessToken(accessToken, jwtUtil.getExpiration(), sessionId);
            tokenStore.storeRefreshToken(nextRefreshToken, jwtUtil.getRefreshExpiration(), sessionId);

            long now = System.currentTimeMillis();
            Map<String, Object> data = new HashMap<>();
            data.put("token", accessToken);
            data.put("accessToken", accessToken);
            data.put("refreshToken", nextRefreshToken);
            data.put("expiresAt", now + jwtUtil.getExpiration());
            data.put("accessExpiresAt", now + jwtUtil.getExpiration());
            data.put("refreshExpiresAt", now + jwtUtil.getRefreshExpiration());
            return CustomResponse.success("Token refreshed", data);
        } catch (Exception ex) {
            tokenStore.removeToken(refreshToken);
            return CustomResponse.error(401, "Refresh token invalid or expired");
        }
    }

    private Map<String, Object> buildAuthPayload(User user) {
        String uid = String.valueOf(user.getUid());
        Integer role = user.getRole();
        String sessionId = UUID.randomUUID().toString().replace("-", "");

        String accessToken = jwtUtil.generateAccessToken(uid, role, sessionId);
        String refreshToken = jwtUtil.generateRefreshToken(uid, role, sessionId);

        tokenStore.storeAccessToken(accessToken, jwtUtil.getExpiration(), sessionId);
        tokenStore.storeRefreshToken(refreshToken, jwtUtil.getRefreshExpiration(), sessionId);

        long now = System.currentTimeMillis();
        Map<String, Object> data = new HashMap<>();
        data.put("token", accessToken);
        data.put("accessToken", accessToken);
        data.put("refreshToken", refreshToken);
        data.put("expiresAt", now + jwtUtil.getExpiration());
        data.put("accessExpiresAt", now + jwtUtil.getExpiration());
        data.put("refreshExpiresAt", now + jwtUtil.getRefreshExpiration());
        data.put("user", user);
        return data;
    }

    private String resolveSessionId(String rawToken) {
        if (!StringUtils.hasText(rawToken)) {
            return null;
        }

        String sid = tokenStore.getSessionIdFromAccessToken(rawToken);
        if (StringUtils.hasText(sid)) {
            return sid;
        }

        try {
            Claims claims = jwtUtil.parseToken(rawToken);
            return jwtUtil.getSessionId(claims);
        } catch (Exception ex) {
            return null;
        }
    }

    private static final Map<String, Integer> DEFAULT_RECOMMEND_CONFIG = new HashMap<>();

    static {
        DEFAULT_RECOMMEND_CONFIG.put("animeMin", 2);
        DEFAULT_RECOMMEND_CONFIG.put("comicMin", 2);
        DEFAULT_RECOMMEND_CONFIG.put("novelMin", 2);
        DEFAULT_RECOMMEND_CONFIG.put("gameMin", 2);
    }

    @GetMapping("/recommend-setting")
    public CustomResponse<?> getRecommendSetting() {
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        if (uid == null) {
            return CustomResponse.success("OK", new HashMap<>(DEFAULT_RECOMMEND_CONFIG));
        }

        User user = userService.getById(uid.intValue());
        if (user == null || !StringUtils.hasText(user.getRecommendConfig())) {
            return CustomResponse.success("OK", new HashMap<>(DEFAULT_RECOMMEND_CONFIG));
        }

        try {
            Map<String, Integer> config = objectMapper.readValue(
                    user.getRecommendConfig(),
                    new TypeReference<Map<String, Integer>>() {
                    }
            );
            return CustomResponse.success("OK", config != null ? config : new HashMap<>(DEFAULT_RECOMMEND_CONFIG));
        } catch (Exception e) {
            log.warn("Failed to parse recommend_config, uid={}", uid, e);
            return CustomResponse.success("OK", new HashMap<>(DEFAULT_RECOMMEND_CONFIG));
        }
    }

    @PutMapping("/recommend-setting")
    public CustomResponse<?> putRecommendSetting(@RequestBody Map<String, Integer> body) {
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        if (uid == null) {
            return CustomResponse.error("Please login first");
        }

        User user = userService.getById(uid.intValue());
        if (user == null) {
            return CustomResponse.error("User not found");
        }

        Map<String, Integer> config = new HashMap<>(DEFAULT_RECOMMEND_CONFIG);
        if (body != null) {
            if (body.containsKey("animeMin")) config.put("animeMin", clampMin(body.get("animeMin")));
            if (body.containsKey("comicMin")) config.put("comicMin", clampMin(body.get("comicMin")));
            if (body.containsKey("novelMin")) config.put("novelMin", clampMin(body.get("novelMin")));
            if (body.containsKey("gameMin")) config.put("gameMin", clampMin(body.get("gameMin")));
        }

        try {
            user.setRecommendConfig(objectMapper.writeValueAsString(config));
            userService.updateById(user);
            return CustomResponse.success("Saved", config);
        } catch (Exception e) {
            log.error("Failed to save recommend_config, uid={}", uid, e);
            return CustomResponse.error("Save failed");
        }
    }

    private static int clampMin(Integer value) {
        if (value == null) return 2;
        if (value < 0) return 0;
        return Math.min(value, 8);
    }

    private String extractToken(String headerToken) {
        if (!StringUtils.hasText(headerToken)) {
            return null;
        }
        String trimmed = headerToken.trim();
        if (trimmed.startsWith("Bearer ")) {
            return trimmed.substring(7);
        }
        return trimmed;
    }
}