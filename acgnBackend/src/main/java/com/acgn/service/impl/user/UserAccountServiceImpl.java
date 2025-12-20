package com.acgn.service.impl.user;

import com.acgn.common.CustomResponse;
import com.acgn.entity.User;
import com.acgn.mapper.UserAccountMapper;
import com.acgn.service.user.UserAccountService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * 用户业务逻辑层实现类
 * 实现 UserAccountService 接口，处理具体业务逻辑
 */
@Service
public class UserAccountServiceImpl extends ServiceImpl<UserAccountMapper, User> implements UserAccountService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 根据用户名查询用户
     * */
    @Override
    public User getByUsername(String username) {
        return baseMapper.getByUsername(username);
    }
    /**
     * 根据邮箱查询用户
     * */
    @Override
    public User getByMail(String mail) {
        return baseMapper.getByMail(mail);
    }

    /**
     * 根据手机号查询用户
     * */
    @Override
    public User getByPhone(String phone) {
        return baseMapper.getByPhone(phone);
    }

    /**
     * 用户注册
     */
    @Override
    public CustomResponse register(String username, String password, String confirmedPassword, String email, Integer role) {
        if (!password.equals(confirmedPassword)) {
            return CustomResponse.error("两次输入的密码不一致");
        }

        User exist = baseMapper.getByUsername(username);
        if (exist != null) {
            return CustomResponse.error("用户名已存在");
        }

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setPassword(passwordEncoder.encode(password));
        newUser.setEmail(email);
        newUser.setRole(role);
        newUser.setStatus(1);
        newUser.setVip(0);
        newUser.setPointsBalance(0);
        newUser.setCreateTime(new Date());
        newUser.setUpdateTime(new Date());

        if (newUser.getNickname() == null || newUser.getNickname().isEmpty()) {
            newUser.setNickname(username);
        }

        this.save(newUser);
        return CustomResponse.success("注册成功", newUser);
    }

    /**
     * 管理员登录
     * */
    @Override
    public CustomResponse adminLogin(String username, String password) {
        User admin = baseMapper.getAdminByUsername(username);
        if (admin == null) {
            return CustomResponse.error("管理员不存在");
        }
        // 校验加密密码
        if (!passwordEncoder.matches(password, admin.getPassword())) {
            return CustomResponse.error("密码错误");
        }
        return CustomResponse.success("管理员登录成功", admin);
    }

}
