package com.acgn.mapper;

import com.acgn.entity.PlaylistTrack;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlaylistTrackMapper extends BaseMapper<PlaylistTrack> {

    List<Long> selectContentIdsOrderBySort(@Param("playlistId") Long playlistId);
}
