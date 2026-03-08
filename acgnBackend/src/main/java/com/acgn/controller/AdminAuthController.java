package com.acgn.controller;

import com.acgn.common.CustomResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class AdminAuthController {

    @GetMapping("/admin/auth/me")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomResponse<Map<String, Object>> me(Authentication authentication) {
        Map<String, Object> m = new HashMap<>();
        List<String> authorities = new ArrayList<>();
        List<String> roles = new ArrayList<>();
        List<String> permissions = new ArrayList<>();
        List<String> scopes = new ArrayList<>();

        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String value = authority == null ? null : authority.getAuthority();
            if (value == null) {
                continue;
            }
            authorities.add(value);
            if (value.startsWith("ROLE_")) {
                roles.add(value);
            } else if (value.startsWith("PERM_")) {
                permissions.add(value);
            }
        }
        if (roles.contains("ROLE_SUPER_ADMIN")) {
            scopes.add("*");
        } else if (roles.contains("ROLE_ADMIN")) {
            scopes.add("content");
            scopes.add("operation");
        }

        m.put("name", authentication.getName());
        m.put("authorities", authorities);
        m.put("roles", roles);
        m.put("permissions", permissions);
        m.put("scopes", scopes);
        return CustomResponse.success(m);
    }
}
