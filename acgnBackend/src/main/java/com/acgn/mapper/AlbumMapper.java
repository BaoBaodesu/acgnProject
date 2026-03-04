package com.acgn.mapper;

import com.acgn.dto.music.AlbumCardDto;
import com.acgn.entity.Album;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AlbumMapper extends BaseMapper<Album> {

    List<AlbumCardDto> selectNewAlbums(@Param("limit") int limit);

    List<AlbumCardDto> selectHotAlbums(@Param("limit") int limit);

    List<AlbumCardDto> selectAlbumsByArtist(@Param("artistId") Long artistId);

    List<AlbumCardDto> selectAlbumsByArtistIdInMusicArtist(@Param("artistId") Long artistId);

    List<AlbumCardDto> selectAlbumsByArtistName(@Param("artistName") String artistName);

    List<AlbumCardDto> selectLibraryAlbums(@Param("userId") Long userId);

    List<AlbumCardDto> selectLibraryAlbumsOrderByRecent(@Param("userId") Long userId, @Param("limit") int limit);

    List<AlbumCardDto> selectAlbumsByKeyword(@Param("keyword") String keyword);

    List<AlbumCardDto> selectAllPublishedAlbums(@Param("offset") int offset, @Param("limit") int limit);

    long countAllPublishedAlbums();

    int logicDeleteAlbum(@Param("id") Long id);

    int logicDeleteAlbumsBatch(@Param("ids") List<Long> ids);
}
