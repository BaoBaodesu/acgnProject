package com.acgn.mapper;

import com.acgn.entity.Game;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface GameMapper extends BaseMapper<Game> {

    IPage<Game> selectByCondition(Page<?> page, @Param("dto") Object dto);

    /**
     * 查询包含指定平台 code 的游戏 id 列表（platform_codes 逗号分隔）
     */
    @Select("SELECT id FROM game WHERE FIND_IN_SET(#{code}, COALESCE(REPLACE(platform_codes, ' ', ''), '')) > 0")
    List<Long> selectIdsByPlatformCode(@Param("code") String code);
}
    
