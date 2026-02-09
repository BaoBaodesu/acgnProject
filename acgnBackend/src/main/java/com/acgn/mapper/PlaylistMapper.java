package com.acgn.mapper;

import com.acgn.dto.music.PlaylistCardDto;
import com.acgn.dto.music.PlaylistAdminDto;
import com.acgn.dto.music.PlaylistAdminQuery;
import com.acgn.entity.Playlist;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PlaylistMapper extends BaseMapper<Playlist> {

    List<PlaylistCardDto> selectRecommendPlaylists(@Param("limit") int limit);

    List<PlaylistCardDto> selectTopPlaylists(@Param("limit") int limit);

    List<PlaylistCardDto> selectLibraryPlaylists(@Param("limit") int limit);

    List<PlaylistCardDto> selectPlaylistsByKeyword(@Param("keyword") String keyword);

    List<PlaylistAdminDto> selectAdminPlaylists(Page<?> page, @Param("query") PlaylistAdminQuery query);

    Long countAdminPlaylists(@Param("query") PlaylistAdminQuery query);

    int logicDeletePlaylist(@Param("id") Long id);

    int logicDeletePlaylistsBatch(@Param("ids") List<Long> ids);
}
