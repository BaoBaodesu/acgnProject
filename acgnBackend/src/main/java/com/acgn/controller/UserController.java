package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.entity.User;
import com.acgn.service.user.UserService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // 分页获取用户
    @GetMapping("/list")
    public CustomResponse list(@RequestParam int page,
                               @RequestParam int size,
                               @RequestParam(required = false) String keyword,
                               @RequestParam(required = false) Integer role) {
        IPage<User> userPage = userService.getUserList(page, size, keyword, role);
        return CustomResponse.success("获取成功", userPage);
    }
    // 删除用户
    @DeleteMapping("/{uid}")
    public CustomResponse delete(@PathVariable Integer uid) {
        if (userService.deleteUser(uid)) {
            return CustomResponse.success("删除成功");
        } else {
            return CustomResponse.error("删除失败");
        }
    }
    // 修改用户
    @PutMapping("/update")
    public CustomResponse update(@RequestBody User user) {
        if (userService.updateUser(user)) {
            return CustomResponse.success("更新成功");
        } else {
            return CustomResponse.error("更新失败");
        }
    }

    @PutMapping("/{uid}")
    public CustomResponse updateUser(@PathVariable Integer uid, @RequestBody User user) {
        user.setUid(uid);
        boolean updated = userService.updateById(user);
        if (updated) {
            return CustomResponse.success("更新成功", user);
        } else {
            return CustomResponse.error("更新失败");
        }
    }


    /**
     * 添加用户
     */
    @PostMapping("/add")
    public CustomResponse addUser(@RequestBody User user) {
        // 校验必填
        if (user.getUsername() == null || user.getPassword() == null || user.getNickname() == null) {
            return CustomResponse.error("账号、密码、昵称不能为空");
        }

        // 检查用户名是否已存在
        User exist = userService.getByUsername(user.getUsername());
        if (exist != null) {
            return CustomResponse.error("用户名已存在");
        }

        // 邮箱唯一性校验
        if (user.getRole() != null) {
            User existByEmail = userService.getByEmailAndRole(user.getEmail(), user.getRole());
            if (existByEmail != null) {
                return CustomResponse.error("该角色下邮箱已存在");
            }
        }


        // 加密密码
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // 默认值（防止前端没传）
        if (user.getGender() == null) user.setGender(2);
        if (user.getStatus() == null) user.setStatus(1);
        if (user.getVip() == null) user.setVip(0);
        if (user.getPointsBalance() == null) user.setPointsBalance(0);
        if (user.getRole() == null) user.setRole(0);

        boolean saved = userService.save(user);
        return saved ? CustomResponse.success("添加成功", user) : CustomResponse.error("添加失败");
    }


    /**
     * 上传用户头像
     */
    @PostMapping("/upload/avatar")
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

    /**
     * 删除用户头像
     */
    @DeleteMapping("/delete/avatar")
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
