package com.acgn.service.comic;

import com.acgn.entity.ComicPage;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface ComicPageService extends IService<ComicPage> {

    ComicPage addPage(ComicPage page);

    boolean removePage(Long pageId);

    boolean removeByChapter(Long chapterId);

    boolean reorderPages(Long chapterId, List<Long> orderedPageIds);

    boolean replacePages(Long chapterId, List<ComicPage> pages);
}