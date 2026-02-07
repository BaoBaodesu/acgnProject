package com.acgn.mapper;

import com.acgn.dto.person.ArtistDto;
import com.acgn.entity.Person;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PersonMapper extends BaseMapper<Person> {

    /**
     * 查询用户资料库中的艺人
     */
    List<ArtistDto> selectLibraryArtists(@Param("uid") Long uid, @Param("limit") Integer limit);

    /**
     * 根据ID查询艺人详情
     */
    ArtistDto getById(@Param("id") Long id);

    /**
     * 搜索艺人（用于管理端选择器）
     */
    List<ArtistDto> search(@Param("keyword") String keyword, @Param("limit") Integer limit);

    /**
     * 批量查询艺人
     */
    List<ArtistDto> getByIds(@Param("list") List<Long> ids);
}
