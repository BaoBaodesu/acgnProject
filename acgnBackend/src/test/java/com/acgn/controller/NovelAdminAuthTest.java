package com.acgn.controller;

import com.acgn.entity.Novel;
import com.acgn.entity.User;
import com.acgn.service.novel.NovelService;
import com.acgn.service.token.TokenStore;
import com.acgn.service.user.UserService;
import com.acgn.util.JwtUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class NovelAdminAuthTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TokenStore tokenStore;

    @MockBean
    private UserService userService;

    @MockBean
    private NovelService novelService;

    @Test
    @DisplayName("管理员 token 访问 /admin/auth/me 返回 200")
    void adminTokenShouldPass() throws Exception {
        User admin = new User();
        admin.setUid(1);
        admin.setUsername("admin");
        admin.setPassword("pwd");
        admin.setRole(1);
        when(userService.getById(1)).thenReturn(admin);

        String token = issueToken(1, 1);

        mockMvc.perform(get("/admin/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("普通用户 token 访问 /admin/auth/me 返回 403")
    void userTokenShouldBeForbidden() throws Exception {
        User user = new User();
        user.setUid(2);
        user.setUsername("user");
        user.setPassword("pwd");
        user.setRole(0);
        when(userService.getById(2)).thenReturn(user);

        String token = issueToken(2, 0);

        mockMvc.perform(get("/admin/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("管理员可访问轻小说管理列表接口")
    void adminTokenCanAccessNovelPage() throws Exception {
        User admin = new User();
        admin.setUid(3);
        admin.setUsername("admin2");
        admin.setPassword("pwd");
        admin.setRole(1);
        when(userService.getById(3)).thenReturn(admin);
        when(novelService.pageQuery(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new Page<Novel>(1, 10));

        String token = issueToken(3, 1);

        mockMvc.perform(get("/admin/novel/page")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("超级管理员可访问轻小说管理列表接口")
    void superAdminTokenCanAccessNovelPage() throws Exception {
        User superAdmin = new User();
        superAdmin.setUid(4);
        superAdmin.setUsername("super_admin");
        superAdmin.setPassword("pwd");
        superAdmin.setRole(2);
        when(userService.getById(4)).thenReturn(superAdmin);
        when(novelService.pageQuery(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new Page<Novel>(1, 10));

        String token = issueToken(4, 2);

        mockMvc.perform(get("/admin/novel/page")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("普通用户访问轻小说管理列表接口返回 403")
    void userTokenCannotAccessNovelPage() throws Exception {
        User user = new User();
        user.setUid(5);
        user.setUsername("user2");
        user.setPassword("pwd");
        user.setRole(0);
        when(userService.getById(5)).thenReturn(user);

        String token = issueToken(5, 0);

        mockMvc.perform(get("/admin/novel/page")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("无 token 访问 /admin/auth/me 返回 401")
    void noTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    private String issueToken(int uid, int role) {
        String token = jwtUtil.generateToken(String.valueOf(uid), role);
        tokenStore.storeToken(token, jwtUtil.getExpiration());
        return token;
    }
}
