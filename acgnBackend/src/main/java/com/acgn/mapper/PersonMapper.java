package com.acgn.mapper;

import com.acgn.dto.music.ArtistDto;
import com.acgn.entity.Person;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PersonMapper extends BaseMapper<Person> {

    List<ArtistDto> selectLibraryArtists(@Param("uid") Long uid, @Param("limit") Integer limit);

    ArtistDto getById(@Param("id") Long id);

    List<ArtistDto> search(@Param("keyword") String keyword, @Param("limit") Integer limit);

    List<ArtistDto> getByIds(@Param("list") List<Long> ids);

    /** 按用户播放次数取常听艺人 Top-N（action=1 播放） */
    List<ArtistDto> selectTopArtistsByPlayCount(@Param("uid") Long uid, @Param("limit") int limit);

    /** 全站近期播放最多的艺人 Top-N（冷启动用） */
    List<ArtistDto> selectTopArtistsGlobal(@Param("limit") int limit);
}
