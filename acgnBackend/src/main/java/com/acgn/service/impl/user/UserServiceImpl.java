package com.acgn.service.impl.user;

import com.acgn.entity.User;
import com.acgn.service.user.UserService;
import com.acgn.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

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
                        .or().like(User::getMail, keyword);
            }
        }

        if (role != null) {
            wrapper.eq(User::getRole, role);
        }

        return this.page(userPage, wrapper);
    }



    @Override
    public boolean deleteUser(Integer uid) {
        return this.removeById(uid);
    }

    @Override
    public boolean updateUser(User user) {
        return this.updateById(user);
    }
}
