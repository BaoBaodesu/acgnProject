package com.acgn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.acgn.entity.ContentStats;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ContentStatsMapper extends BaseMapper<ContentStats> {

    int increaseLikeCount(@Param("contentId") long contentId, @Param("delta") int delta);

    int increaseCollectCount(@Param("contentId") long contentId, @Param("delta") int delta);
}
