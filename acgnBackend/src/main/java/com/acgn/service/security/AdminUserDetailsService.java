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
        Integer role = admin.getRole();
        if (role == null || role == 0) {
            throw new UsernameNotFoundException("无管理员权限");
        }

        List<GrantedAuthority> auths = new ArrayList<>();
        if (role == 2) {
            auths.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
            auths.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        } else if (role == 1) {
            auths.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }

        if (auths.isEmpty()) {
            throw new UsernameNotFoundException("无管理员权限");
        }

        return new org.springframework.security.core.userdetails.User(
                admin.getUsername(),
                admin.getPassword(),
                auths
        );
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
