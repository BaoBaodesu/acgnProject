package com.acgn.service.comic;

import com.acgn.entity.Comic;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

public interface ComicService extends IService<Comic> {

    Long createWithContent(Comic comic, Long contentId, String title, String coverUrl, Integer status);

    boolean updateWithContent(Comic comic, Long contentId, String title, String coverUrl, Integer status);

    Page<Comic> pageQuery(Page<Comic> page, String keyword, Integer status, Integer sourceType, Integer seriesType);

    boolean removeAll(Long id);
}
