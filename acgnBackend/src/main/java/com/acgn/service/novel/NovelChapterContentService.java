package com.acgn.service.novel;

import com.acgn.entity.NovelChapterContent;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Optional;

public interface NovelChapterContentService extends IService<NovelChapterContent> {

    Optional<NovelChapterContent> findByChapterId(Long chapterId);

    boolean removeByChapterIds(List<Long> chapterIds);

    boolean removeByChapterIdsForce(List<Long> chapterIds);

    /**
     * 物理删除单章内容
     */
    boolean removeByChapterIdForce(Long chapterId);
}
