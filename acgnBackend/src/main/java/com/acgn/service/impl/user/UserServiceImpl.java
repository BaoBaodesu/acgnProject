package com.acgn.service.impl.user;

import com.acgn.config.StorageProperties;
import com.acgn.entity.User;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.support.StoragePathUtils;
import com.acgn.service.user.UserService;
import com.acgn.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final StorageProperties storageProperties;
    private final LocalStorageService localStorageService;

    @Override
    public IPage<User> getUserList(int page, int size, String keyword, Integer role) {
        Page<User> userPage = new Page<>(page, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            // 判断是否为纯数字
            if (keyword.matches("\\d+")) {
                // 数字 → 优先精确匹配 uid 或 role_id
                wrapper.eq(User::getUid, Integer.parseInt(keyword))
                        .or().eq(User::getRoleId, Integer.parseInt(keyword));
            } else {
                // 非数字 → 模糊搜索 username / nickname / mail
                wrapper.like(User::getUsername, keyword)
                        .or().like(User::getNickname, keyword)
                        .or().like(User::getEmail, keyword);
            }
        }

        if (role != null) {
            wrapper.eq(User::getRole, role);
        }

        return this.page(userPage, wrapper);
    }


    @Override
    public boolean deleteUser(Integer uid) {
        // 先查出用户
        User user = this.getById(uid);
        if (user == null) {
            return false;
        }

        // 删除头像文件（如果存在且不是默认头像）
        if (user.getAvatar() != null && !user.getAvatar().isEmpty()) {
            String relativePath = resolveRelativePath(user.getAvatar());
            if (relativePath != null) {
                try {
                    localStorageService.delete(relativePath);
                } catch (IOException ignored) {
                }
            }
        }

        // 删除数据库记录
        return this.removeById(uid);
    }

    @Override
    public boolean updateUser(User user) {
        return this.updateById(user);
    }

    @Override
    public User getByUsername(String username) {
        return this.getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username)
                .last("LIMIT 1"));
    }

    @Override
    public String saveUserAvatar(Integer uid, MultipartFile file) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        String fileName = UUID.randomUUID().toString() + suffix;

        String relativePath = localStorageService.save(file, "avatar", fileName);

        // 构造访问 URL
        String url = StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);

        // 更新数据库用户头像
        User user = this.getById(uid);
        if (user != null) {
            // 删除旧文件
            String oldAvatar = user.getAvatar();
            if (oldAvatar != null && !oldAvatar.isEmpty()) {
                String avatarUrl = oldAvatar.trim();
                if (avatarUrl.startsWith("//")) avatarUrl = avatarUrl.substring(1);
                if (!avatarUrl.startsWith("/")) avatarUrl = "/" + avatarUrl;
                String oldRelative = resolveRelativePath(avatarUrl);
                if (oldRelative != null) {
                    try {
                        localStorageService.delete(oldRelative);
                    } catch (IOException ignored) {
                    }
                }
            }

            user.setAvatar(url);
            this.updateById(user);
        }

        return url;
    }

    private String resolveRelativePath(String url) {
        if (url == null) {
            return null;
        }
        String prefix = StoragePathUtils.normalizedAccessPrefix(storageProperties.getPublicPrefix());
        String value = url.trim();
        if (value.startsWith("//")) {
            value = value.substring(1);
        }
        if (!value.startsWith("/")) {
            value = "/" + value;
        }
        if (!value.startsWith(prefix)) {
            return null;
        }
        String rel = value.substring(prefix.length());
        rel = rel.replaceFirst("^/+", "");
        return "/" + rel;
    }

    @Override
    public User getByEmailAndRole(String email, Integer role) {
        return lambdaQuery()
                .eq(User::getEmail, email)
                .eq(User::getRole, role)
                .one();
    }

}
