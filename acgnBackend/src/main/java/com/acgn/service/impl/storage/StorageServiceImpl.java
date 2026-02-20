package com.acgn.service.impl.storage;

import com.acgn.service.storage.StorageService;
import com.acgn.service.storage.cover.CoverStorageService;
import com.acgn.service.storage.dto.ComicArchiveResult;
import com.acgn.service.storage.novel.NovelStorageService;
import com.acgn.service.storage.video.VideoStorageService;
import com.acgn.service.storage.comic.ComicStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    private final CoverStorageService coverStorageService;
    private final VideoStorageService videoStorageService;
    private final ComicStorageService comicStorageService;
    private final NovelStorageService novelStorageService;

    @Override
    public String saveCover(MultipartFile file, String category, Long contentId, String fileNameHint) throws IOException {
        return coverStorageService.saveCover(file, category, contentId, fileNameHint);
    }

    @Override
    public String saveVideo(MultipartFile file, Long animeId, String animeTitle, Integer episodeNo, String quality, Integer durationSeconds) throws IOException {
        return videoStorageService.saveVideo(file, animeId, animeTitle, episodeNo, quality, durationSeconds);
    }

    @Override
    public CompletableFuture<ComicArchiveResult> storeComicArchive(MultipartFile archive, Long contentId, Integer chapterNo, Long chapterId, String comicTitle, String chapterTitle) throws IOException {
        return comicStorageService.storeComicArchive(archive, contentId, chapterNo, chapterId, comicTitle, chapterTitle);
    }

    @Override
    public CompletableFuture<ComicArchiveResult> overwriteComicArchive(MultipartFile archive, Long contentId, Integer chapterNo, Long chapterId, String comicTitle, String chapterTitle) throws IOException {
        return comicStorageService.overwriteComicArchive(archive, contentId, chapterNo, chapterId, comicTitle, chapterTitle);
    }

    @Override
    public ComicArchiveResult rearrangeComicPages(Long contentId, Integer chapterNo, Long chapterId, List<Long> orderedPageIds, String comicTitle, String chapterTitle) throws IOException {
        return comicStorageService.rearrangeComicPages(contentId, chapterNo, chapterId, orderedPageIds, comicTitle, chapterTitle);
    }

    @Override
    public String saveNovelRaw(MultipartFile file, Long novelId, String fileNameHint) throws IOException {
        return novelStorageService.saveNovelRaw(file, novelId, fileNameHint);
    }

    @Override
    public boolean deleteNovelRaw(Long novelId) throws IOException {
        return novelStorageService.deleteNovelRaw(novelId);
    }


    @Override
    public java.nio.file.Path saveNovelVolumeRawEpub(MultipartFile file, Long novelId, Long volumeId) throws IOException {
        return novelStorageService.saveVolumeRawEpub(file, novelId, volumeId);
    }

    @Override
    public java.nio.file.Path extractNovelEpub(Long novelId, Long volumeId, java.nio.file.Path epubFile) throws IOException {
        return novelStorageService.extractEpub(novelId, volumeId, epubFile);
    }

    @Override
    public java.nio.file.Path resolveNovelExtractRoot(Long novelId, Long volumeId) {
        return novelStorageService.resolveExtractRoot(novelId, volumeId);
    }

    @Override
    public java.nio.file.Path resolveNovelExtractFile(Long novelId, Long volumeId, String relPath) {
        return novelStorageService.resolveExtractFile(novelId, volumeId, relPath);
    }

    @Override
    public boolean deleteNovelVolume(Long novelId, Long volumeId) throws IOException {
        return novelStorageService.deleteNovelVolume(novelId, volumeId);
    }

    @Override
    public void deleteNovelAll(Long novelId) throws IOException {
        novelStorageService.deleteNovelAll(novelId);
    }

    @Override
    public boolean deleteComicAssets(Long contentId, Integer chapterNo, Long chapterId) throws IOException {
        return comicStorageService.deleteComicAssets(contentId, chapterNo, chapterId);
    }

    @Override
    public boolean deleteComicPage(Long pageId) {
        return comicStorageService.deleteComicPage(pageId);
    }

    @Override
    public boolean deleteCoverByUrl(String coverUrl) {
        return coverStorageService.deleteCoverByUrl(coverUrl);
    }

    @Override
    public boolean deleteVideosByContentId(Long contentId) {
        return videoStorageService.deleteVideosByContentId(contentId);
    }

    @Override
    public boolean deleteVideosByEpisodeId(Long episodeId) {
        return videoStorageService.deleteVideosByEpisodeId(episodeId);
    }
}
