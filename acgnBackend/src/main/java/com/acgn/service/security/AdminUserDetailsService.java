package com.acgn.service.security;

import com.acgn.entity.User;
import com.acgn.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminUserDetailsService implements UserDetailsService {

    private final UserService userService;

    @Override
    public UserDetails loadUserByUsername(String username) {
        User admin = resolveAdminUser(username);
        if (admin == null) {
            throw new UsernameNotFoundException("管理员不存在");
        }
        int role = admin.getRole() == null ? 0 : admin.getRole();
        if (role == 0) {
            throw new UsernameNotFoundException("无管理员权限");
        }

        List<GrantedAuthority> auths = buildAuthorities(role);
        if (auths.isEmpty()) {
            throw new UsernameNotFoundException("无管理员权限");
        }

        return new org.springframework.security.core.userdetails.User(
                admin.getUsername(),
                admin.getPassword(),
                auths
        );
    }

    private static List<GrantedAuthority> buildAuthorities(int role) {
        List<GrantedAuthority> list = new ArrayList<>();
        list.add(new SimpleGrantedAuthority("ROLE_USER"));
        if (role >= 1) {
            list.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
        if (role >= 2) {
            list.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
            if (list.stream().noneMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()))) {
                list.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            }
        }
        return list;
    }

    private User resolveAdminUser(String identifier) {
        if (identifier == null) {
            return null;
        }
        try {
            Integer uid = Integer.valueOf(identifier);
            User admin = userService.getById(uid);
            if (admin != null) {
                return admin;
            }
        } catch (NumberFormatException ignored) {
            // fallback to username lookup
        }
        return userService.getByUsername(identifier);
    }
}
