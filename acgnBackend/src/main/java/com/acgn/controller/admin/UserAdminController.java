package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.entity.User;
import com.acgn.service.user.UserService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@RestController
@RequestMapping("/admin/user")
public class UserAdminController {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private LoginUserProvider loginUserProvider;

    @GetMapping("/list")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public CustomResponse list(@RequestParam int page,
                               @RequestParam int size,
                               @RequestParam(required = false) String keyword,
                               @RequestParam(required = false) Integer role) {
        IPage<User> userPage = userService.getUserList(page, size, keyword, role);
        return CustomResponse.success("获取成功", userPage);
    }

    @DeleteMapping("/{uid}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public CustomResponse delete(@PathVariable Integer uid) {
        Long currentUserId = loginUserProvider.getCurrentUserIdOrNull();
        if (currentUserId != null && currentUserId.equals(uid.longValue())) {
            return CustomResponse.error("不能删除当前登录账号");
        }
        if (userService.deleteUser(uid)) {
            return CustomResponse.success("删除成功");
        } else {
            return CustomResponse.error("删除失败");
        }
    }

    @PutMapping("/update")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public CustomResponse update(@RequestBody User user) {
        Long currentUserId = loginUserProvider.getCurrentUserIdOrNull();
        if (currentUserId != null && user.getUid() != null
                && currentUserId.equals(user.getUid().longValue())
                && user.getStatus() != null && user.getStatus() == 0) {
            return CustomResponse.error("不能禁用当前登录账号");
        }
        if (userService.updateUser(user)) {
            return CustomResponse.success("更新成功");
        } else {
            return CustomResponse.error("更新失败");
        }
    }

    @PutMapping("/{uid}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public CustomResponse updateUser(@PathVariable Integer uid, @RequestBody User user) {
        Long currentUserId = loginUserProvider.getCurrentUserIdOrNull();
        if (currentUserId != null && currentUserId.equals(uid.longValue())
                && user.getStatus() != null && user.getStatus() == 0) {
            return CustomResponse.error("不能禁用当前登录账号");
        }
        user.setUid(uid);
        boolean updated = userService.updateById(user);
        if (updated) {
            return CustomResponse.success("更新成功", user);
        } else {
            return CustomResponse.error("更新失败");
        }
    }

    @PostMapping("/add")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public CustomResponse addUser(@RequestBody User user) {
        if (user.getUsername() == null || user.getPassword() == null || user.getNickname() == null) {
            return CustomResponse.error("账号、密码、昵称不能为空");
        }

        User exist = userService.getByUsername(user.getUsername());
        if (exist != null) {
            return CustomResponse.error("用户名已存在");
        }

        if (user.getRole() != null) {
            User existByEmail = userService.getByEmailAndRole(user.getEmail(), user.getRole());
            if (existByEmail != null) {
                return CustomResponse.error("该角色下邮箱已存在");
            }
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        if (user.getGender() == null) user.setGender(2);
        if (user.getStatus() == null) user.setStatus(1);
        if (user.getVip() == null) user.setVip(0);
        if (user.getRole() == null) user.setRole(0);

        boolean saved = userService.save(user);
        return saved ? CustomResponse.success("添加成功", user) : CustomResponse.error("添加失败");
    }

    @PostMapping("/upload/avatar")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public CustomResponse uploadAvatar(@RequestParam("file") MultipartFile file,
                                       @RequestParam("uid") Integer uid) {
        if (file.isEmpty()) {
            return CustomResponse.error("上传文件为空");
        }
        try {
            String url = userService.saveUserAvatar(uid, file);
            return CustomResponse.success("上传成功", url);
        } catch (IOException e) {
            return CustomResponse.error("文件保存失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/delete/avatar")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public CustomResponse deleteAvatar(@RequestParam("path") String path) {
        try {
            File file = new File(System.getProperty("user.dir") + path);
            if (file.exists()) {
                file.delete();
                return CustomResponse.success("旧头像删除成功");
            }
            return CustomResponse.error("文件不存在");
        } catch (Exception e) {
            return CustomResponse.error("删除失败: " + e.getMessage());
        }
    }
}
