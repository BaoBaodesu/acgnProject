package com.acgn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.acgn.entity.Content;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ContentMapper extends BaseMapper<Content> {

    @Delete("DELETE FROM content WHERE id = #{id}")
    int deletePhysicalById(@Param("id") Long id);
}