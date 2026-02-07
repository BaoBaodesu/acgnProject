package com.acgn.mapper;

import com.acgn.entity.HomeCarouselItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface HomeCarouselItemMapper extends BaseMapper<HomeCarouselItem> {

    @Select("SELECT MAX(sort_order) FROM home_carousel_item WHERE config_id = #{configId}")
    Integer selectMaxSortOrder(Long configId);

    @Update("UPDATE home_carousel_item SET click_count = click_count + 1 WHERE id = #{id}")
    void incrementClickCount(Long id);

    @Update("UPDATE home_carousel_item SET exposure_count = exposure_count + 1 WHERE id = #{id}")
    void incrementExposureCount(Long id);
}
