package com.acgn.service.storage.novel;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface NovelStorageService {

    String saveNovelRaw(MultipartFile file, Long novelId, String fileNameHint) throws IOException;

    boolean deleteNovelRaw(Long novelId) throws IOException;

    String saveNovelVolumeRaw(MultipartFile file, Long novelId, Long volumeId, String fileNameHint) throws IOException;

    java.nio.file.Path ensureNovelVolumeExtractDir(Long novelId, Long volumeId) throws IOException;

    boolean deleteNovelVolumeAssets(Long novelId, Long volumeId) throws IOException;

    java.nio.file.Path resolveNovelVolumeExtractRoot(Long novelId, Long volumeId);

}
