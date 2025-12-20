package com.acgn.mapper;

import com.acgn.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 点数增减，保证不会出现负数余额。
     */
    @Update("UPDATE user SET points_balance = points_balance + #{delta} WHERE uid = #{uid} AND points_balance + #{delta} >= 0")
    int changePoints(@Param("uid") Long uid, @Param("delta") int delta);
}
