package com.acgn.service.user;

import com.acgn.common.CustomResponse;
import com.acgn.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 用户业务逻辑层接口
 * 定义用户登录、注册、管理员登录等业务方法
 */
public interface UserAccountService extends IService<User> {

    /**
     * 根据用户名查询用户
     * @param username 用户名
     * @return 用户对象，如果不存在返回 null
     */
    User getByUsername(String username);

    /**
     * 根据邮箱查询用户
     * @param email 邮箱
     * @return 用户对象，如果不存在返回 null
     */
    User getByMail(String email);

    /**
     * 根据手机号查询用户
     * @param phone 手机号
     * @return 用户对象，如果不存在返回 null
     */
    User getByPhone(String phone);

    /**
     * 用户注册
     * @param username 用户名
     * @param password 密码
     * @param confirmedPassword 确认密码
     * @param email 邮箱
     * @param role 角色（0普通用户，1管理员，2超级管理员）
     * @return 响应对象
     */
    CustomResponse register(String username, String password, String confirmedPassword, String email, Integer role);

    /**
     * 管理员登录
     * @param username 管理员账号
     * @param password 管理员密码
     * @return 响应对象
     */
    CustomResponse adminLogin(String username, String password);
}
