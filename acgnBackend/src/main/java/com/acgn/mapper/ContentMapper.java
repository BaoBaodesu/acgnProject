package com.acgn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.acgn.entity.Content;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ContentMapper extends BaseMapper<Content> {

    @Delete("DELETE FROM content WHERE id = #{id}")
    int deletePhysicalById(@Param("id") Long id);

    @Update("UPDATE content SET is_deleted = 1, status = 3, update_time = NOW() WHERE id = #{id} AND is_deleted = 0")
    int markDeletedById(@Param("id") Long id);

    @Update("UPDATE content SET is_deleted = 0, status = #{status}, update_time = NOW() WHERE id = #{id}")
    int restoreById(@Param("id") Long id, @Param("status") Integer status);
}
