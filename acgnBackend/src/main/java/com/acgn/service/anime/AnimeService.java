// service/anime/AnimeService.java
package com.acgn.service.anime;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.acgn.entity.Anime;
import com.acgn.entity.AnimeDetail;
import com.acgn.entity.Tag;

import java.util.List;

public interface AnimeService extends IService<Anime> {
    Long createWithContent(Anime base, AnimeDetail detail, String title, String coverUrl, Integer status, List<Tag> tags);
    boolean updateWithDetail(Anime base, AnimeDetail detail, String title, String coverUrl, Integer status, List<Tag> tags);
    AnimeDetail getDetail(Long animeId);
    Page<Anime> pageQuery(Page<Anime> page, String keyword, Integer status, String region, boolean includeAll);
    boolean updateShelfStatus(Long id, boolean online);
    boolean removeAll(Long id);
}
