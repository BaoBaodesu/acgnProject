package com.acgn.mapper;

import com.acgn.entity.NovelVolume;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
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

    /** 管理端：查询某小说下所有卷（含已下架），按 volume_index 排序 */
    @Select("SELECT * FROM novel_volume WHERE novel_id = #{novelId} ORDER BY volume_index ASC, id ASC")
    List<NovelVolume> selectByNovelIdIncludeDeleted(@Param("novelId") Long novelId);

    /** 按 id + novelId 查询（含已下架），用于管理端更新 */
    @Select("SELECT * FROM novel_volume WHERE id = #{id} AND novel_id = #{novelId}")
    NovelVolume selectByIdAndNovelId(@Param("id") Long id, @Param("novelId") Long novelId);

    /** 物理删除卷（忽略 is_deleted，直接 DELETE） */
    @Delete("DELETE FROM novel_volume WHERE id = #{id}")
    int deletePhysicalById(@Param("id") Long id);
}
