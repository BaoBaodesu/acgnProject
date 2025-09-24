package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.entity.User;
import com.acgn.service.email.SendEmailService;
import com.acgn.service.user.UserAccountService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.Date;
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
    private UserAccountService userAccountService;

    @Autowired
    private SendEmailService sendEmailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
        return CustomResponse.success("登录成功", user);
    }

    /**
     * 发送邮箱验证码接口
     *
     * @param map     包含 email 的请求参数
     * @param session HttpSession，用于存储验证码
     * @return 发送验证码结果响应对象
     */
    @PostMapping("/sendEmailCode")
    public CustomResponse sendEmailCode(@RequestBody Map<String, String> map, HttpSession session) {
        String email = map.get("email");
        if (StringUtils.isEmpty(email)) {
            return CustomResponse.error("邮箱不能为空");
        }

        // 生成随机 6 位数字验证码
        String code = String.valueOf((int) ((Math.random() * 9 + 1) * 100000));
        log.info("邮箱验证码发送到 {} ，验证码为 {}", email, code);

        // 存储到 Session，有效期默认依赖 Session 超时时间（可配置为 5 分钟）
        session.setAttribute("emailCode:" + email, code);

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
     * 用户邮箱验证码登录接口
     * @param map 包含 email code
     * @return 登录结果
     */
    @PostMapping("/loginByEmail")
    public CustomResponse loginByEmail(@RequestBody Map<String, String> map, HttpSession session) {
        String email = map.get("email");
        String code = map.get("code");

        // 从 session 中获取验证码
        Object savedCode = session.getAttribute("emailCode:" + email);

        if (savedCode == null) {
            return CustomResponse.error("验证码已过期，请重新获取");
        }
        if (!savedCode.equals(code)) {
            return CustomResponse.error("验证码错误");
        }

        User user = userAccountService.getByMail(email);
        if (user == null) {
            return CustomResponse.error("用户不存在");
        }

        // 清理验证码，避免重复使用
        session.removeAttribute("emailCode:" + email);

        return CustomResponse.success("登录成功", user);
    }

    /**
     * 用户注册接口
     * @param map 包含 username password confirmedPassword
     * @return 注册结果
     */

    @PostMapping("/register")
    public CustomResponse register(@RequestBody Map<String, String> map, HttpSession session) {
        String username = map.get("username");
        String password = map.get("password");
        String confirmedPassword = map.get("confirmedPassword");
        String email = map.get("email");
        String code = map.get("code");

        if (!password.equals(confirmedPassword)) {
            return CustomResponse.error("两次输入的密码不一致");
        }

        // 从 session 中获取验证码
        Object savedCode = session.getAttribute("emailCode:" + email);
        if (savedCode == null || !savedCode.equals(code)) {
            return CustomResponse.error("验证码错误或已过期");
        }

        // 调用 Service 注册（加密逻辑在 Service 层）
        CustomResponse response = userAccountService.register(username, password, confirmedPassword);

        System.out.println("【注册】验证码已使用 → " + code);
        session.removeAttribute("emailCode:" + email);

        return response;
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
        return userAccountService.adminLogin(username, password);
    }
}
