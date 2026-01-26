package com.acgn.service.comic;

import com.acgn.dto.PageResult;
import com.acgn.dto.comic.ComicInteractionStateDTO;
import com.acgn.dto.comic.MyFavoriteComicDTO;
import com.acgn.dto.comic.MyFollowComicDTO;

public interface ComicInteractionService {

    boolean toggleLike(long uid, long contentId);

    boolean toggleDislike(long uid, long contentId);

    boolean toggleFavoriteSeries(long uid, long contentId);

    boolean toggleFollow(long uid, long contentId);

    boolean toggleFavoriteChapter(long uid, long contentId, long chapterId, int chapterIndex);

    void saveChapterProgress(long uid, long contentId, long chapterId, int chapterIndex);

    ComicInteractionStateDTO getInteractionState(long uid, long contentId);

    PageResult<MyFollowComicDTO> pageMyFollowComic(long uid, int pageNo, int pageSize);

    PageResult<MyFavoriteComicDTO> pageMyFavoriteComic(long uid, int pageNo, int pageSize);
}
