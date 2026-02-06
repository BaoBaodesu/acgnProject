package com.acgn.service.storage.comic;

import com.acgn.service.storage.dto.ComicArchiveResult;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface ComicStorageService {

    CompletableFuture<ComicArchiveResult> storeComicArchive(MultipartFile archive,
                                                            Long contentId,
                                                            Integer chapterNo,
                                                            Long chapterId,
                                                            String comicTitle,
                                                            String chapterTitle) throws IOException;

    CompletableFuture<ComicArchiveResult> overwriteComicArchive(MultipartFile archive,
                                                               Long contentId,
                                                               Integer chapterNo,
                                                               Long chapterId,
                                                               String comicTitle,
                                                               String chapterTitle) throws IOException;

    ComicArchiveResult rearrangeComicPages(Long contentId,
                                           Integer chapterNo,
                                           Long chapterId,
                                           List<Long> orderedPageIds,
                                           String comicTitle,
                                           String chapterTitle) throws IOException;

    boolean deleteComicAssets(Long contentId, Integer chapterNo, Long chapterId) throws IOException;

    boolean deleteComicPage(Long pageId);
}
