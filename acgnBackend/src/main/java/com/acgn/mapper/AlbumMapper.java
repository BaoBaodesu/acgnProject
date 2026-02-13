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

    List<AlbumCardDto> selectAlbumsByArtist(@Param("artistId") Long artistId);

    List<AlbumCardDto> selectAlbumsByArtistName(@Param("artistName") String artistName);

    List<AlbumCardDto> selectLibraryAlbums(@Param("userId") Long userId);

    List<AlbumCardDto> selectAlbumsByKeyword(@Param("keyword") String keyword);

    List<AlbumCardDto> selectLibraryAlbumsByUid(@Param("uid") Long uid, @Param("offset") int offset, @Param("size") int size);

    long countLibraryAlbumsByUid(@Param("uid") Long uid);

    List<AlbumCardDto> selectAlbumsPage(@Param("keyword") String keyword, @Param("offset") int offset, @Param("size") int size);

    long countAlbums(@Param("keyword") String keyword);

    int logicDeleteAlbum(@Param("id") Long id);

    int logicDeleteAlbumsBatch(@Param("ids") List<Long> ids);
}
