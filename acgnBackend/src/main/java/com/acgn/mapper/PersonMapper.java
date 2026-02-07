package com.acgn.mapper;

import com.acgn.dto.person.ArtistDto;
import com.acgn.entity.Person;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PersonMapper extends BaseMapper<Person> {

    List<ArtistDto> selectLibraryArtists(@Param("uid") Long uid, @Param("limit") Integer limit);

    ArtistDto getById(@Param("id") Long id);

    List<ArtistDto> search(@Param("keyword") String keyword, @Param("limit") Integer limit);

    List<ArtistDto> getByIds(@Param("list") List<Long> ids);
}
