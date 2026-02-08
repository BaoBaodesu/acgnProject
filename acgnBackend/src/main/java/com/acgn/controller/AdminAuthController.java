package com.acgn.controller;

import com.acgn.common.CustomResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class AdminAuthController {

    @GetMapping("/admin/auth/me")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomResponse<Map<String, Object>> me(Authentication authentication) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", authentication.getName());
        m.put("authorities", authentication.getAuthorities());
        return CustomResponse.success(m);
    }
}
