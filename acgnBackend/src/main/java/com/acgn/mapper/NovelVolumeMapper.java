package com.acgn.mapper;

import com.acgn.entity.NovelVolume;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface NovelVolumeMapper extends BaseMapper<NovelVolume> {

    @Select("SELECT COALESCE(MAX(volume_index), 0) FROM novel_volume WHERE novel_id = #{novelId} AND is_deleted = 0")
    int selectMaxVolumeIndexByNovelId(@Param("novelId") Long novelId);

    @Select("SELECT * FROM novel_volume WHERE novel_id = #{novelId} AND is_deleted = 0 ORDER BY volume_index ASC")
    List<NovelVolume> selectByNovelId(@Param("novelId") Long novelId);
}
