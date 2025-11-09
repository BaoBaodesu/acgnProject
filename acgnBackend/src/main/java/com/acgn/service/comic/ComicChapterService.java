package com.acgn.service.comic;

import com.acgn.entity.ComicChapter;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface ComicChapterService extends IService<ComicChapter> {

    ComicChapter createChapter(ComicChapter chapter);

    boolean updateChapter(ComicChapter chapter);

    boolean deleteChapter(Long chapterId);

    Page<ComicChapter> pageByComic(Page<ComicChapter> page, Long comicId, Integer status);

    boolean adjustChapterNumbers(Long comicId, List<Long> chapterIdsInOrder);

    boolean removeByComicId(Long comicId);
}