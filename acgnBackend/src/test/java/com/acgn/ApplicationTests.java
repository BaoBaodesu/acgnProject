package com.acgn;

import com.acgn.common.CustomResponse;
import com.acgn.entity.User;
import com.acgn.service.email.SendEmailService;
import com.acgn.service.user.UserAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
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
        String username = "root";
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

    @Test
    public void encodePassword() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("123456");
        System.out.println("加密后的密码: " + hash);
    }

    /**
     * 测试用户注册 + 删除
     */
    @Test
    public void testUserRegisterAndDelete() {
        String username = "test_user";
        String password = "123456";
        String email = "test_user@example.com";
        Integer role = 0; // 普通用户

        // 1. 注册用户
        CustomResponse response = userAccountService.register(username, password, password, email, role);
        System.out.println("注册结果：" + response);

        // 2. 校验注册是否成功
        User user = userAccountService.getByUsername(username);
        assert user != null : "注册失败，未找到用户";
        System.out.println("注册后的用户：" + user);

        // 3. 再次尝试用相同邮箱注册（应失败）
        CustomResponse duplicateResponse = userAccountService.register("test_user2", password, password, email, role);
        System.out.println("重复注册结果：" + duplicateResponse);

        // 4. 删除该用户（清理测试数据）
        if (user != null) {
            userAccountService.removeById(user.getUid());
            System.out.println("测试用户已删除");
        }
    }

    @Autowired
    private MockMvc mockMvc;

    /** 测试获取用户列表接口 /user/list */
    @Test
    public void testGetUserList() throws Exception {
        mockMvc.perform(get("/user/list")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andDo(result -> System.out.println("用户列表响应: " + result.getResponse().getContentAsString()));
    }


    @Test
    public void testUploadAvatar() throws Exception {
        // 构造一个模拟的图片文件
        MockMultipartFile file = new MockMultipartFile(
                "file",                             // 参数名，要和接口里 @RequestParam("file") 对应
                "test-avatar.png",                  // 文件名
                MediaType.IMAGE_PNG_VALUE,          // 文件类型
                "fake-image-content".getBytes()     // 文件内容（这里随便写点）
        );

        // 假设要上传的用户ID是 1
        mockMvc.perform(multipart("/user/uploadAvatar")
                        .file(file)
                        .param("uid", "1"))
                .andDo(print())  // 打印请求和响应详情
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("上传成功"));
    }

}


