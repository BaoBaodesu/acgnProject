package com.acgn.service.novel;

import com.acgn.dto.PageResult;
import com.acgn.dto.novel.MyFavoriteNovelDTO;
import com.acgn.dto.novel.MyFollowNovelDTO;
import com.acgn.dto.novel.NovelInteractionStateDTO;

public interface NovelInteractionService {

    boolean toggleLike(long uid, long contentId);

    boolean toggleDislike(long uid, long contentId);

    boolean toggleFavoriteBook(long uid, long contentId);

    boolean toggleSubscribe(long uid, long contentId);

    boolean toggleFavoriteChapter(long uid, long contentId, long chapterId, int chapterIndex);

    void saveChapterProgress(long uid, long contentId, long chapterId, int chapterIndex, int percent);

    NovelInteractionStateDTO getInteractionState(long uid, long contentId);

    PageResult<MyFollowNovelDTO> pageMyFollowNovel(long uid, int pageNo, int pageSize);

    PageResult<MyFavoriteNovelDTO> pageMyFavoriteNovel(long uid, int pageNo, int pageSize);
}
