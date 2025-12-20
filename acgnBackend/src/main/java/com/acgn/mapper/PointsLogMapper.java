package com.acgn.mapper;

import com.acgn.entity.PointsLog;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PointsLogMapper extends BaseMapper<PointsLog> {

    @Select("SELECT * FROM points_log WHERE uid = #{uid} ORDER BY create_time DESC")
    List<PointsLog> selectByUid(@Param("uid") Long uid);
}
