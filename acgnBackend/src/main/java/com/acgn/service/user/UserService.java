package com.acgn.service.user;

import com.acgn.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface UserService extends IService<User> {

    /**
     * 分页查询用户列表（可带关键字搜索）
     *
     * @param page      当前页
     * @param size      每页数量
     * @param keyword   搜索关键字（可为空）
     * @param role      用户角色（可为空，0普通 1管理员 2超级管理员）
     * @return 分页结果
     */
    IPage<User> getUserList(int page, int size, String keyword,Integer role);

    /**
     * 根据UID删除用户
     *
     * @param uid 用户ID
     * @return 是否成功
     */
    boolean deleteUser(Integer uid);

    /**
     * 更新用户信息
     */
    boolean updateUser(User user);

    /**
     * 根据用户名查询
     */
    User getByUsername(String username);

    /**
     * 保存用户头像并返回可访问的路径
     */
    String saveUserAvatar(Integer uid, MultipartFile file) throws IOException;

    /**
     * 根据邮箱和角色查询
     * 用于保证邮箱在相同角色下唯一
     * @param email 邮箱
     * @param role 角色（0 普通用户，1 管理员，2 超级管理员）
     * @return 用户对象
     */
    User getByEmailAndRole(String email, Integer role);
}
