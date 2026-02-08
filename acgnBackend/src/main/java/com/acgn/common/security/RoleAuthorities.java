package com.acgn.common.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.List;

public final class RoleAuthorities {

    private RoleAuthorities() {}

    public static List<GrantedAuthority> fromRoleInt(Integer role) {
        int r = role == null ? 0 : role;
        List<GrantedAuthority> list = new ArrayList<>();
        list.add(new SimpleGrantedAuthority("ROLE_USER"));

        if (r >= 1) {
            list.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        if (r >= 2) {
            list.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
            // 保险：即便没有层级，也确保 SUPER_ADMIN 拥有 ADMIN
            if (list.stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
                list.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            }
        }
        return list;
    }
}
