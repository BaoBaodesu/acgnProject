package com.acgn.mapper.game;

import com.acgn.entity.game.Game;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;

public interface GameMapper extends BaseMapper<Game> {

    IPage<Game> selectByCondition(Page<?> page, @Param("dto") Object dto);
}
    
