package com.acgn.mapper;

import com.acgn.entity.Novel;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NovelMapper extends BaseMapper<Novel> {

    @Delete("DELETE FROM novel WHERE id = #{id}")
    int deletePhysicalById(@Param("id") Long id);
}
