package com.acgn.mapper;

import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.entity.Playlist;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlaylistMapper extends BaseMapper<Playlist> {

    List<PlaylistCardDto> selectRecommendPlaylists(@Param("limit") int limit);

    List<PlaylistCardDto> selectTopPlaylists(@Param("limit") int limit);

    List<PlaylistCardDto> selectLibraryPlaylists(@Param("limit") int limit);

    List<PlaylistCardDto> selectPlaylistsByKeyword(@Param("keyword") String keyword);

    int logicDeletePlaylist(@Param("id") Long id);

    int logicDeletePlaylistsBatch(@Param("ids") List<Long> ids);
}
