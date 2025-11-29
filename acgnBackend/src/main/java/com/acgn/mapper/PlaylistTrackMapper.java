package com.acgn.mapper;

import com.acgn.dto.music.TrackDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlaylistTrackMapper {

    List<TrackDto> selectTracksByPlaylistId(@Param("playlistId") Long playlistId);
}
