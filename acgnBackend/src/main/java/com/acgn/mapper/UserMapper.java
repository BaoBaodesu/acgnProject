package com.acgn.mapper;

import com.acgn.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT * FROM user WHERE uid = #{uid} FOR UPDATE")
    User selectByIdForUpdate(@Param("uid") Long uid);
}
