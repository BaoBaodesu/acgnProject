package com.acgn.mapper;

import com.acgn.dto.music.ArtistDto;
import com.acgn.entity.Person;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PersonMapper extends BaseMapper<Person> {

    ArtistDto selectArtistDetail(@Param("artistId") Long artistId);

    List<ArtistDto> selectArtistsByKeyword(@Param("keyword") String keyword);

    List<ArtistDto> selectLibraryArtists(@Param("userId") Long userId, @Param("limit") int limit);
}
