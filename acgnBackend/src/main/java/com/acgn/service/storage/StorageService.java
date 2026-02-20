package com.acgn.service.storage;

import com.acgn.service.storage.dto.ComicArchiveResult;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 存储服务接口。
 * 提示：参数 animeId 在后端可作为 contentId 使用（番剧或视频内容均可）。
 */
public interface StorageService {

    /**
     * 保存封面图片。返回可外部访问的相对 URL（例如 /cover/...）
     * @param file         上传文件
     * @param category     分类（如 "video" / "anime"...）
     * @param contentId    内容ID（可为番剧/视频的 contentId）
     * @param fileNameHint 文件名提示（参与生成时间戳文件名）
     */
    String saveCover(MultipartFile file,
                     String category,
                     Long contentId,
                     String fileNameHint) throws IOException;

    /**
     * 保存视频文件。返回可外部访问的相对 URL（例如 /video/...）
     * @param file        上传文件（视频）
     * @param animeId     内容ID（沿用你现有命名；实际可用作 contentId）
     * @param animeTitle  标题（用于生成文件名）
     * @param episodeNo   集数
     * @param quality     清晰度（如 1080P）
     */
    String saveVideo(MultipartFile file,
                     Long animeId,
                     String animeTitle,
                     Integer episodeNo,
                     String quality,
                     Integer durationSeconds) throws IOException;

    /**
     * 异步保存漫画压缩包（zip/cbz），并返回解压后页面列表及元信息。
     */
    CompletableFuture<ComicArchiveResult> storeComicArchive(MultipartFile archive,
                                                            Long contentId,
                                                            Integer chapterNo,
                                                            Long chapterId,
                                                            String comicTitle,
                                                            String chapterTitle) throws IOException;

    /**
     * 覆盖保存漫画压缩包（若目录已存在会先删除再保存）。
     */
    CompletableFuture<ComicArchiveResult> overwriteComicArchive(MultipartFile archive,
                                                               Long contentId,
                                                               Integer chapterNo,
                                                               Long chapterId,
                                                               String comicTitle,
                                                               String chapterTitle) throws IOException;

    /**
     * 根据新的页面顺序重命名文件并返回最新元信息。
     */
    ComicArchiveResult rearrangeComicPages(Long contentId,
                                          Integer chapterNo,
                                          Long chapterId,
                                          List<Long> orderedPageIds,
                                          String comicTitle,
                                          String chapterTitle) throws IOException;

    /**
     * 保存原始小说文件，按 novelId 归档在 /novel/raw/{novelId}/ 目录下。
     * @return 相对存储路径（便于后续定位）
     */
    String saveNovelRaw(MultipartFile file, Long novelId, String fileNameHint) throws IOException;

    /**
     * 删除小说原始文件目录。
     */
    boolean deleteNovelRaw(Long novelId) throws IOException;


    java.nio.file.Path saveNovelVolumeRawEpub(MultipartFile file, Long novelId, Long volumeId) throws IOException;

    java.nio.file.Path extractNovelEpub(Long novelId, Long volumeId, java.nio.file.Path epubFile) throws IOException;

    java.nio.file.Path resolveNovelExtractRoot(Long novelId, Long volumeId);

    java.nio.file.Path resolveNovelExtractFile(Long novelId, Long volumeId, String relPath);

    boolean deleteNovelVolume(Long novelId, Long volumeId) throws IOException;

    void deleteNovelAll(Long novelId) throws IOException;

    /**
     * 删除漫画章节目录。
     */
    boolean deleteComicAssets(Long contentId, Integer chapterNo, Long chapterId) throws IOException;

    /**
     * 删除漫画单页（含物理文件与数据记录）。
     */
    boolean deleteComicPage(Long pageId);
    /**
     * 根据对外访问 URL 删除封面物理文件。
     * 仅处理位于 cover 访问前缀下的 URL，返回是否执行了物理删除。
     */
    boolean deleteCoverByUrl(String coverUrl);

    /**
     * 根据内容ID删除对应目录下的所有视频文件。
     *
     * @param contentId 内容ID（通常与番剧ID一致）
     * @return 是否尝试了物理删除
     */
    boolean deleteVideosByContentId(Long contentId);

    /**
     * 根据分集ID删除对应视频媒资文件。
     *
     * @param episodeId 分集ID
     * @return 是否尝试了物理删除
     */
    boolean deleteVideosByEpisodeId(Long episodeId);
}
