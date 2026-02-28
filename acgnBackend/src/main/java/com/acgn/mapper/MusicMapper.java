package com.acgn.mapper;

import com.acgn.dto.music.MusicSourceDto;
import com.acgn.dto.music.TrackDetailDto;
import com.acgn.dto.music.TrackDto;
import com.acgn.entity.Music;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MusicMapper extends BaseMapper<Music> {

    List<TrackDto> selectNewReleases(@Param("limit") int limit);

    List<TrackDto> selectHotTracks(@Param("limit") int limit);

    List<TrackDto> selectTracksByIds(@Param("ids") List<Long> ids);

    List<TrackDto> selectTracksByContentIds(@Param("ids") List<Long> ids);

    TrackDetailDto selectTrackDetail(@Param("trackId") Long trackId);

    List<MusicSourceDto> selectTrackSources(@Param("trackId") Long trackId);

    List<TrackDto> searchTracks(@Param("keyword") String keyword);

    List<TrackDto> selectHotTracksByArtist(@Param("artistId") Long artistId, @Param("limit") int limit);

    List<TrackDto> selectTracksByAlbumId(@Param("albumId") Long albumId);

    List<TrackDto> selectTracksByPrimaryArtistId(@Param("artistId") Long artistId, @Param("limit") Integer limit);

    List<TrackDto> selectTracksByArtistName(@Param("artistName") String artistName, @Param("limit") Integer limit);

    int logicDeleteTrack(@Param("id") Long id);

    int logicDeleteTracksBatch(@Param("ids") List<Long> ids);

    int deleteSourcesByContentId(@Param("id") Long id);

    int deleteSourcesByContentIds(@Param("ids") List<Long> ids);

    /** 解除指定专辑与歌曲的关联（将 album_id、album 置空），用于删除专辑时保留歌曲 */
    int clearAlbumRefByAlbumId(@Param("albumId") Long albumId);

    /** 批量解除专辑与歌曲的关联 */
    int clearAlbumRefByAlbumIds(@Param("albumIds") List<Long> albumIds);
}
