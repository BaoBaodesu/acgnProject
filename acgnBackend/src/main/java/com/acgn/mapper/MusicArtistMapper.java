package com.acgn.mapper;

import com.acgn.entity.MusicArtist;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MusicArtistMapper extends BaseMapper<MusicArtist> {

    void batchInsert(@Param("list") List<MusicArtist> list);

    void deleteByMusicId(@Param("musicId") Long musicId);

    List<Long> getArtistIdsByMusicId(@Param("musicId") Long musicId);

    List<Long> getMusicIdsByArtistId(@Param("artistId") Long artistId);
}
