package com.acgn.service.comic;

import com.acgn.entity.Comic;
import com.acgn.entity.Tag;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface ComicService extends IService<Comic> {

    Long createWithContent(Comic comic, Long contentId, String title, String coverUrl, Integer status, List<Tag> tags);

    boolean updateWithContent(Comic comic, Long contentId, String title, String coverUrl, Integer status, List<Tag> tags);

    Page<Comic> pageQuery(Page<Comic> page, String keyword, Integer status, Integer sourceType, Integer seriesType);

    boolean removeAll(Long id);
}
