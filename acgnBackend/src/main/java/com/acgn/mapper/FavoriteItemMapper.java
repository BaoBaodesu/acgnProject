package com.acgn.mapper;

import com.acgn.entity.FavoriteItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FavoriteItemMapper extends BaseMapper<FavoriteItem> {

    Page<FavoriteItem> selectPageByFavoriteId(Page<?> page,
                                              @Param("favoriteId") long favoriteId,
                                              @Param("targetType") int targetType);
}
