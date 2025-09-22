package com.acgn;

import com.acgn.common.CustomResponse;
import com.acgn.entity.User;
import com.acgn.service.email.SendEmailService;
import com.acgn.service.user.UserAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class ApplicationTests {

    @Autowired
    private UserAccountService userAccountService;

    @Test
    public void testFindByUsername() {
        User user = userAccountService.getByUsername("baobao");
        System.out.println(user);
    }

    /**
     * 测试管理员登录
     */
    @Test
    public void testAdminLogin() {
        String username = "root"; // 假设数据库里已经有超级管理员
        String password = "123456";

        CustomResponse response = userAccountService.adminLogin(username, password);
        System.out.println("管理员登录结果：" + response);
    }

    /**
     * 测试普通用户登录
     */
    @Test
    public void testUserLogin() {
        String username = "baobao";
        String password = "123456"; // 这里要和数据库里存储的密码一致（如果是BCrypt加密，需要用匹配方法）

        User user = userAccountService.getByUsername(username);
        if (user == null) {
            System.out.println("用户不存在");
        } else if (!user.getPassword().equals(password)) {
            System.out.println("密码错误");
        } else {
            System.out.println("用户登录成功：" + user.getUsername());
        }
    }
    /**
     * 测试用户邮箱验证码登录
     */
    @Autowired
    private SendEmailService sendEmailService;

    @Test
    public void testSendMail() {
        sendEmailService.sendSimpleEmail("目标邮箱@qq.com", "测试邮件", "这是一封测试邮件");
    }
}
