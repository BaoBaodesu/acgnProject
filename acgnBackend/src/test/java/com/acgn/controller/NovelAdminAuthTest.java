package com.acgn.controller;

import com.acgn.util.JwtUtil;
import com.acgn.entity.User;
import com.acgn.service.token.TokenStore;
import com.acgn.service.user.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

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

    @Test
    @DisplayName("管理员 token 访问 /admin/auth/me 返回 200")
    void adminTokenShouldPass() throws Exception {
        User admin = new User();
        admin.setUid(1);
        admin.setUsername("admin");
        admin.setPassword("pwd");
        admin.setRole(1);
        when(userService.getById(1)).thenReturn(admin);

        String token = jwtUtil.generateToken("1", 1);
        tokenStore.storeToken(token, jwtUtil.getExpiration());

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

        String token = jwtUtil.generateToken("2", 0);
        tokenStore.storeToken(token, jwtUtil.getExpiration());

        mockMvc.perform(get("/admin/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("无 token 访问 /admin/auth/me 返回 401")
    void noTokenShouldBeUnauthorized() throws Exception {
        mockMvc.perform(get("/admin/auth/me"))
                .andExpect(status().isUnauthorized());
    }
}
