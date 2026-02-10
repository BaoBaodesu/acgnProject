package com.acgn.service.novel;

import com.acgn.entity.NovelChapter;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface NovelChapterService extends IService<NovelChapter> {

    List<NovelChapter> listByNovel(Long novelId);

    List<NovelChapter> listByVolume(Long novelId, Long volumeId);

    List<Long> listAllChapterIdsByNovel(Long novelId);

    boolean reorderChapters(Long novelId, List<Long> orderedChapterIds);

    boolean removeByNovelId(Long novelId);

    boolean removeByNovelIdForce(Long novelId);

    boolean removeByIdsForce(List<Long> chapterIds);
}
