package com.acgn.mapper;

import com.acgn.entity.HomePageConfig;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface HomePageConfigMapper extends BaseMapper<HomePageConfig> {

    @Select("SELECT MAX(version) FROM home_page_config")
    Integer selectMaxVersion();
}
