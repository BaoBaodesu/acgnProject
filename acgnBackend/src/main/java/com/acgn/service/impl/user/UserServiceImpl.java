package com.acgn.service.impl.user;

import com.acgn.config.StorageProperties;
import com.acgn.entity.User;
import com.acgn.service.storage.local.LocalStorageService;
import com.acgn.service.storage.support.StorageFileUtils;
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
            // 闁告帇鍊栭弻鍥及椤栨碍鍎婂☉鎾规閸戜粙寮弶璺ㄦ憻
            if (keyword.matches("\\d+")) {
                // 闁轰焦婢橀悺?闁?濞村吋锚閸樻稓鍒掗崜褉鈧﹢宕犺ぐ鎺戝赋 uid 闁?role_id
                wrapper.eq(User::getUid, Integer.parseInt(keyword))
                        .or().eq(User::getRoleId, Integer.parseInt(keyword));
            } else {
                // 闂傚牏鍋為弳鐔衡偓?闁?婵☆垽绱曠涵锕傚箹濠婂懎鍋?username / nickname / mail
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
        // 闁稿繐鐗婇悡锟犲礄閾忚鏆忛柟?
        User user = this.getById(uid);
        if (user == null) {
            return false;
        }

        // 闁告帞濞€濞呭孩寰勯弶鎴濆壖闁哄倸娲ｅ▎銏ゆ晬閸繍娲ら柡瀣矊閻°劑宕烽妸銈囩懍濞戞挸绉靛Σ鍛婎渶濡鍚囧鑸垫綑閸庢岸鏁?
        if (user.getAvatar() != null && !user.getAvatar().isEmpty()) {
            String relativePath = resolveRelativePath(user.getAvatar());
            if (relativePath != null) {
                try {
                    localStorageService.delete(relativePath);
                } catch (IOException ignored) {
                }
            }
        }

        // 闁告帞濞€濞呭酣寮悧鍫濈ウ閹煎瓨鎹侀鍥亹?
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
        User user = this.getById(uid);
        if (user == null) {
            throw new IllegalArgumentException("User not found");
        }

        String ext = StorageFileUtils.getExt(file.getOriginalFilename());
        if (ext.isEmpty()) {
            ext = "jpg";
        }
        String safeUsername = StorageFileUtils.sanitizeForFileName(user.getUsername(), "account");
        String safeNickname = StorageFileUtils.sanitizeForFileName(user.getNickname(), "nickname");
        String fileName = uid + "_" + safeUsername + "_" + safeNickname + "." + ext;

        String relativePath = localStorageService.saveWithoutDate(file, "avatar", fileName);
        String url = StoragePathUtils.normalizeUrl(storageProperties.getPublicPrefix(), relativePath);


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
