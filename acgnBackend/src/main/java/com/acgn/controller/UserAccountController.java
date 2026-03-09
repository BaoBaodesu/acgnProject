package com.acgn.controller;

import com.acgn.util.JwtUtil;
import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.config.RedisConfig;
import com.acgn.entity.User;
import com.acgn.service.email.SendEmailService;
import com.acgn.service.token.TokenStore;
import com.acgn.service.user.UserAccountService;
import com.acgn.service.user.UserService;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户账户相关接口控制器
 * 提供用户登录、注册、管理员登录等接口
 */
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

    /**
     * 用户登录接口（账号 + 密码）
     * @param map 包含 username password
     * @return 登录结果
     */
    @PostMapping("/login")
    public CustomResponse login(@RequestBody Map<String, String> map) {
        String username = map.get("username");
        String password = map.get("password");

        User user = userAccountService.getByUsername(username);
        if (user == null) {
            return CustomResponse.error("用户不存在");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            return CustomResponse.error("密码错误");
        }

        user.setLastLoginTime(new Date());
        userAccountService.updateById(user);

        // 用 JwtUtil 生成 token
        String token = jwtUtil.generateToken(user.getUid().toString(), user.getRole());
        tokenStore.storeToken(token, jwtUtil.getExpiration());

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("user", user);

        return CustomResponse.success("登录成功", data);
    }

    /**
     * 发送邮箱验证码
     * 验证码会存储到 Redis（有效期 5 分钟）
     * @param map 包含 email, scene(register/login)
     * @return 发送结果
     */
    @PostMapping("/sendEmailCode")
    public CustomResponse sendEmailCode(@RequestBody Map<String, String> map) {
        String email = map.get("email");
        String type = map.get("type"); // login 或 register
        Integer role = map.get("role") != null ? Integer.valueOf(map.get("role")) : 0;


        if (StringUtils.isEmpty(email)) {
            return CustomResponse.error("邮箱不能为空");
        }
        email = email.trim().toLowerCase();

        // 登录 → 邮箱必须存在
        if ("login".equalsIgnoreCase(type)) {
            User exist = userAccountService.getByMail(email);
            if (exist == null) {
                return CustomResponse.error("邮箱未注册");
            }
        }

        // 注册 → 邮箱在同一角色下不能重复
        if ("register".equalsIgnoreCase(type)) {
            User exist = userService.getByEmailAndRole(email, role);
            if (exist != null) {
                return CustomResponse.error("该角色下邮箱已存在");
            }
        }

        String code = String.valueOf((int)((Math.random() * 9 + 1) * 100000));
        redisConfig.saveCode(email, code); // 存到 Redis
        System.out.println("【开发模式】邮箱验证码：" + code);

        //        try {
        //            // 发送邮件
        //            sendEmailService.sendSimpleEmail(email, "登录验证码", "您的验证码是：" + code + "（5分钟内有效）");
        //        } catch (Exception e) {
        //            log.error("邮件发送失败", e);
        //            return CustomResponse.error("验证码发送失败，请稍后再试");
        //        }

        return CustomResponse.success("验证码发送成功", null);
    }


    /**
     * 用户邮箱验证码登录
     * @param map 包含 email, code
     */
    @PostMapping("/loginByEmail")
    public CustomResponse loginByEmail(@RequestBody Map<String, String> map) {
        String email = map.get("email");
        String code = map.get("code");

        // 校验验证码
        String savedCode = redisConfig.getCode(email);
        if (savedCode == null || !savedCode.equals(code)) {
            return CustomResponse.error("验证码错误或已过期");
        }
        redisConfig.removeCode(email);

        // 校验邮箱必须存在
        User user = userAccountService.getByMail(email);
        if (user == null) {
            return CustomResponse.error("用户不存在");
        }

        String token = jwtUtil.generateToken(user.getUid().toString(), user.getRole());
        tokenStore.storeToken(token, jwtUtil.getExpiration());

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("user", user);

        return CustomResponse.success("登录成功", data);
    }


    /**
     * 用户注册接口
     * 校验验证码 + 邮箱唯一（按角色）
     */
    @PostMapping("/register")
    public CustomResponse register(@RequestBody Map<String, String> map) {
        String username = map.get("username");
        String password = map.get("password");
        String confirmedPassword = map.get("confirmedPassword");
        String email = map.get("email");
        String code = map.get("code");
        Integer role = map.get("role") != null ? Integer.valueOf(map.get("role")) : 0;

        if (!password.equals(confirmedPassword)) {
            return CustomResponse.error("两次输入的密码不一致");
        }

        // 校验验证码
        String savedCode = redisConfig.getCode(email);
        if (savedCode == null || !savedCode.equals(code)) {
            return CustomResponse.error("验证码错误或已过期");
        }
        redisConfig.removeCode(email);

        // 校验邮箱唯一（同一角色下）
        User existByEmail = userService.getByEmailAndRole(email, role);
        if (existByEmail != null) {
            return CustomResponse.error("该角色下邮箱已存在");
        }

        return userAccountService.register(username, password, confirmedPassword, email, role);
    }


    /**
     * 管理员登录接口
     * @param map 包含 username password
     * @return 登录结果
     */
    @PostMapping("/admin/login")
    public CustomResponse adminLogin(@RequestBody Map<String, String> map) {
        String username = map.get("username");
        String password = map.get("password");

        User admin = userAccountService.getByUsername(username);
        if (admin == null || !passwordEncoder.matches(password, admin.getPassword())) {
            return CustomResponse.error("用户名或密码错误");
        }
        if (admin.getRole() != 1 && admin.getRole() != 2) { // 只允许管理员或超级管理员
            return CustomResponse.error("没有管理员权限");
        }

        // 生成 JWT
        String token = jwtUtil.generateToken(admin.getUid().toString(), admin.getRole());
        tokenStore.storeToken(token, jwtUtil.getExpiration());

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("user", admin);

        return CustomResponse.success("管理员登录成功", data);
    }


    /**
     * 获取用户信息
     */
    @GetMapping("/info")
    public CustomResponse getUserInfo(@RequestHeader("Authorization") String token) {

        String rawToken = extractToken(token);
        if (!tokenStore.isTokenValid(rawToken)) {
            return CustomResponse.error("Token无效或已过期");
        }
        try {
            Claims claims = jwtUtil.parseToken(rawToken);
            Integer uid = Integer.valueOf(claims.getSubject());

            User user = userAccountService.getById(uid);
            if (user == null) {
                return CustomResponse.error("用户不存在");
            }
            return CustomResponse.success("获取成功", user);
        } catch (Exception e) {
            tokenStore.removeToken(rawToken);
            return CustomResponse.error("Token无效或已过期");
        }
    }

    @GetMapping("/{uid}")
    public CustomResponse getUserById(@PathVariable Integer uid) {
        User user = userService.getById(uid);
        if (user == null) {
            return CustomResponse.error("用户不存在");
        }
        return CustomResponse.success("获取成功", user);
    }

    /**
     * 根据邮箱查询用户
     */
    @GetMapping("/getByEmail")
    public CustomResponse getByEmail(@RequestParam String email) {
        if (!StringUtils.hasText(email)) {
            return CustomResponse.error("邮箱不能为空");
        }
        email = email.trim().toLowerCase();
        User user = userAccountService.getByMail(email);
        if (user == null) {
            return CustomResponse.error("用户不存在");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("uid", user.getUid());
        data.put("username", user.getUsername());
        data.put("email", user.getEmail());
        return CustomResponse.success("获取成功", data);
    }



    /**
     * 重置密码
     */
    @PostMapping("/resetPassword")
    public CustomResponse resetPassword(@RequestBody Map<String, String> map) {
        String email = map.get("email");
        String code = map.get("code");
        String newPassword = map.get("newPassword");

        if (!StringUtils.hasText(email) || !StringUtils.hasText(newPassword)) {
            return CustomResponse.error("参数不完整");
        }
        email = email.trim().toLowerCase();

        User user = userAccountService.getByMail(email);
        if (user == null) {
            return CustomResponse.error("用户不存在");
        }

        String savedCode = redisConfig.getCode(email);
        if (savedCode == null || !savedCode.equals(code)) {
            return CustomResponse.error("验证码错误或已过期");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userAccountService.updateById(user);

        redisConfig.removeCode(email);

        return CustomResponse.success("密码已重置");
    }

    // UserAccountController.java
    @PostMapping("/changePassword")
    public CustomResponse changePassword(@RequestHeader("Authorization") String token,
                                         @RequestBody Map<String, String> map) {
        String newPassword = map.get("newPassword");
        if (!StringUtils.hasText(newPassword)) {
            return CustomResponse.error("新密码不能为空");
        }

        try {

            String rawToken = extractToken(token);
            if (!tokenStore.isTokenValid(rawToken)) {
                return CustomResponse.error("Token无效或已过期");
            }

            // 从 JWT 取 uid
            Claims claims = jwtUtil.parseToken(token.replace("Bearer ", ""));
            Integer uid = Integer.valueOf(claims.getSubject());

            User user = userAccountService.getById(uid);
            if (user == null) {
                return CustomResponse.error("用户不存在");
            }

            user.setPassword(passwordEncoder.encode(newPassword));
            userAccountService.updateById(user);
            return CustomResponse.success("密码已重置");
        } catch (Exception e) {
            String rawToken = extractToken(token);
            tokenStore.removeToken(rawToken);
            return CustomResponse.error("Token无效或已过期");
        }
    }

    @PostMapping("/logout")
    public CustomResponse logout(@RequestHeader("Authorization") String token) {
        String rawToken = extractToken(token);
        tokenStore.removeToken(rawToken);
        return CustomResponse.success("退出成功");
    }

    private static final Map<String, Integer> DEFAULT_RECOMMEND_CONFIG = new HashMap<>();
    static {
        DEFAULT_RECOMMEND_CONFIG.put("animeMin", 2);
        DEFAULT_RECOMMEND_CONFIG.put("comicMin", 2);
        DEFAULT_RECOMMEND_CONFIG.put("novelMin", 2);
        DEFAULT_RECOMMEND_CONFIG.put("gameMin", 2);
    }

    @GetMapping("/recommend-setting")
    public CustomResponse getRecommendSetting() {
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        if (uid == null) {
            return CustomResponse.success("获取成功", new HashMap<>(DEFAULT_RECOMMEND_CONFIG));
        }
        User user = userService.getById(uid.intValue());
        if (user == null || !StringUtils.hasText(user.getRecommendConfig())) {
            return CustomResponse.success("获取成功", new HashMap<>(DEFAULT_RECOMMEND_CONFIG));
        }
        try {
            Map<String, Integer> config = objectMapper.readValue(user.getRecommendConfig(), new TypeReference<Map<String, Integer>>() {});
            return CustomResponse.success("获取成功", config != null ? config : new HashMap<>(DEFAULT_RECOMMEND_CONFIG));
        } catch (Exception e) {
            log.warn("解析 recommend_config 失败 uid={}", uid, e);
            return CustomResponse.success("获取成功", new HashMap<>(DEFAULT_RECOMMEND_CONFIG));
        }
    }

    @PutMapping("/recommend-setting")
    public CustomResponse putRecommendSetting(@RequestBody Map<String, Integer> body) {
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        if (uid == null) {
            return CustomResponse.error("请先登录");
        }
        User user = userService.getById(uid.intValue());
        if (user == null) {
            return CustomResponse.error("用户不存在");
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
            return CustomResponse.success("保存成功", config);
        } catch (Exception e) {
            log.error("保存 recommend_config 失败 uid={}", uid, e);
            return CustomResponse.error("保存失败");
        }
    }

    private static int clampMin(Integer v) {
        if (v == null) return 2;
        if (v < 0) return 0;
        if (v > 8) return 8;
        return v;
    }

    private String extractToken(String headerToken) {
        if (!StringUtils.hasText(headerToken)) {
            return null;
        }
        if (headerToken.startsWith("Bearer ")) {
            return headerToken.substring(7);
        }
        return headerToken;
    }

}
