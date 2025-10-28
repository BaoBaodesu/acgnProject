package com.acgn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.acgn.entity.Video;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface VideoMapper extends BaseMapper<Video> {

    @Delete("DELETE FROM video WHERE id = #{id}")
    int deletePhysicalById(@Param("id") Long id);
}