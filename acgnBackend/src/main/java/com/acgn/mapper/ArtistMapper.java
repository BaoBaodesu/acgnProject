package com.acgn.mapper;

import com.acgn.dto.music.ArtistDto;
import com.acgn.dto.music.PlaylistCardDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ArtistMapper {

    ArtistDto selectArtistById(@Param("artistId") Long artistId);

    List<ArtistDto> selectRecommendArtists(@Param("limit") int limit);

    List<PlaylistCardDto> selectAlbumsByArtist(@Param("artistId") Long artistId);

    List<ArtistDto> searchArtists(@Param("keyword") String keyword);
}
