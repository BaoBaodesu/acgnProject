package com.acgn.service.impl.user;

import com.acgn.config.FileUploadProperties;
import com.acgn.entity.User;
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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final FileUploadProperties fileProps;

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
            String accessPrefix = StoragePathUtils.normalizedAccessPrefix(fileProps.getAccessPath());
            String avatarUrl = user.getAvatar().trim();
            if (avatarUrl.startsWith("//")) avatarUrl = avatarUrl.substring(1);
            if (!avatarUrl.startsWith("/")) avatarUrl = "/" + avatarUrl;
            if (avatarUrl.startsWith(accessPrefix)) {
                String rel = avatarUrl.substring(accessPrefix.length());
                rel = rel.replaceFirst("^/+", "");
                Path base = Paths.get(fileProps.getAvatarPath()).toAbsolutePath().normalize();
                Path target = base.resolve(rel).normalize();
                if (target.startsWith(base)) {
                    try {
                        Files.deleteIfExists(target);
                    } catch (IOException ignored) {
                    }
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

        Path uploadDir = Paths.get(fileProps.getAvatarPath()).toAbsolutePath().normalize();
        Files.createDirectories(uploadDir);
        File dest = uploadDir.resolve(fileName).toFile();
        file.transferTo(dest);

        // 构造访问 URL
        String url = fileProps.getAccessPath().replace("**", "") + fileName;

        // 更新数据库用户头像
        User user = this.getById(uid);
        if (user != null) {
            // 删除旧文件
            String oldAvatar = user.getAvatar();
            if (oldAvatar != null && !oldAvatar.isEmpty()) {
                String accessPrefix = StoragePathUtils.normalizedAccessPrefix(fileProps.getAccessPath());
                String avatarUrl = oldAvatar.trim();
                if (avatarUrl.startsWith("//")) avatarUrl = avatarUrl.substring(1);
                if (!avatarUrl.startsWith("/")) avatarUrl = "/" + avatarUrl;
                if (avatarUrl.startsWith(accessPrefix)) {
                    String rel = avatarUrl.substring(accessPrefix.length());
                    rel = rel.replaceFirst("^/+", "");
                    Path base = Paths.get(fileProps.getAvatarPath()).toAbsolutePath().normalize();
                    Path target = base.resolve(rel).normalize();
                    if (target.startsWith(base)) {
                        try {
                            Files.deleteIfExists(target);
                        } catch (IOException ignored) {
                        }
                    }
                }
            }

            user.setAvatar(url);
            this.updateById(user);
        }

        return url;
    }

    @Override
    public User getByEmailAndRole(String email, Integer role) {
        return lambdaQuery()
                .eq(User::getEmail, email)
                .eq(User::getRole, role)
                .one();
    }

}
