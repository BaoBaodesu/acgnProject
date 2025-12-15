package com.acgn.mapper;

import com.acgn.entity.ContentStats;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ContentStatsMapper extends BaseMapper<ContentStats> {

    int increaseLikeCount(@Param("contentId") long contentId, @Param("delta") int delta);

    int increaseCollectCount(@Param("contentId") long contentId, @Param("delta") int delta);
}
