package com.acgn.mapper;

import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistDetailDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlaylistMapper {

    List<PlaylistCardDto> selectRecommendPlaylists(@Param("limit") int limit);

    List<PlaylistCardDto> selectTopPlaylists(@Param("limit") int limit);

    PlaylistDetailDto selectPlaylistDetail(@Param("playlistId") Long playlistId);

    List<PlaylistCardDto> searchPlaylists(@Param("keyword") String keyword);
}
