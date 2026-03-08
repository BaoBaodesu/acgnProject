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
            list.add(new SimpleGrantedAuthority(AdminPermissions.CONTENT_READ));
            list.add(new SimpleGrantedAuthority(AdminPermissions.CONTENT_WRITE));
            list.add(new SimpleGrantedAuthority(AdminPermissions.CONTENT_DELETE));
            list.add(new SimpleGrantedAuthority(AdminPermissions.NOTIFY_PUBLISH));
        }

        if (r >= 2) {
            list.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
            list.add(new SimpleGrantedAuthority(AdminPermissions.USER_READ));
            list.add(new SimpleGrantedAuthority(AdminPermissions.USER_WRITE));
            list.add(new SimpleGrantedAuthority(AdminPermissions.ADMIN_GRANT));
            list.add(new SimpleGrantedAuthority(AdminPermissions.SYSTEM_CONFIG_INIT));
            list.add(new SimpleGrantedAuthority(AdminPermissions.SYSTEM_CONFIG_PUBLISH));
            list.add(new SimpleGrantedAuthority(AdminPermissions.SYSTEM_CONFIG_ROLLBACK));
            list.add(new SimpleGrantedAuthority(AdminPermissions.SYSTEM_CACHE_REFRESH));
            list.add(new SimpleGrantedAuthority(AdminPermissions.SYSTEM_CACHE_REFRESH_ALL));
            // Defensive fallback in case hierarchy wiring changes.
            if (list.stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
                list.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            }
        }

        return list;
    }
}
