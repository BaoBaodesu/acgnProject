package com.acgn.service.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 存储服务接口。
 * 提示：参数 animeId 在后端可作为 contentId 使用（番剧或视频内容均可）。
 */
public interface StorageService {

    /**
     * 保存封面图片。返回可外部访问的相对 URL（例如 /covers/...）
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
     * 保存视频文件。返回可外部访问的相对 URL（例如 /videos/...）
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
}
