package com.acgn.mapper;

import com.acgn.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 用户数据访问层
 * 继承 MyBatis-Plus 的 BaseMapper，提供基础 CRUD 功能
 * 同时定义一些自定义查询方法
 */
@Mapper
public interface UserAccountMapper extends BaseMapper<User> {

    /**
     * 根据用户名查询用户
     * @param username 用户名
     * @return 用户对象，如果不存在返回 null
     */
    @Select("SELECT * FROM user WHERE username = #{username} LIMIT 1")
    User getByUsername(String username);

    /**
     * 根据邮箱查询用户
     * @param email 邮箱
     * @return 用户对象，如果不存在返回 null
     */
    @Select("SELECT * FROM user WHERE email = #{mail} LIMIT 1")
    User getByMail(String email);

    /**
     * 根据手机号查询用户
     * @param phone 手机号
     * @return 用户对象，如果不存在返回 null
     */
    @Select("SELECT * FROM user WHERE phone = #{phone} LIMIT 1")
    User getByPhone(String phone);

    /**
     * 查询管理员（role=1 或 2）
     * @param username 管理员账号
     * @return 管理员用户对象，如果不存在返回 null
     */
    @Select("SELECT * FROM user WHERE username = #{username} AND role IN (1,2) LIMIT 1")
    User getAdminByUsername(String username);
}
