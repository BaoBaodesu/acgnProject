package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.entity.User;
import com.acgn.service.user.UserService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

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
}
