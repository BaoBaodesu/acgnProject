package com.acgn.service.storage.video;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface VideoStorageService {

    String saveVideo(MultipartFile file,
                     Long contentId,
                     String contentTitle,
                     Integer episodeNo,
                     String quality,
                     Integer durationSeconds) throws IOException;

    boolean deleteVideosByContentId(Long contentId);

    boolean deleteVideosByEpisodeId(Long episodeId);
}

