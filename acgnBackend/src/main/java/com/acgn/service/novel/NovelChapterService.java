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

    /**
     * 物理删除单章
     */
    boolean deleteChapter(Long chapterId);

    /**
     * 批量物理删除章节
     */
    boolean deleteChapters(List<Long> chapterIds);

    /**
     * 上架章节
     */
    boolean publishChapter(Long chapterId);

    /**
     * 下架章节
     */
    boolean unpublishChapter(Long chapterId);
}
