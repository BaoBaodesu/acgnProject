package com.acgn.service.novel;

import com.acgn.entity.NovelChapterContent;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.Collection;
import java.util.Optional;

public interface NovelChapterContentService extends IService<NovelChapterContent> {

    Optional<NovelChapterContent> findByChapterId(Long chapterId);

    boolean removeByChapterIds(Collection<Long> chapterIds);

    boolean removeByChapterIdsForce(Collection<Long> chapterIds);
}
