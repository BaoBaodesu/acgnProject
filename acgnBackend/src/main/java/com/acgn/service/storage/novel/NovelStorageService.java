package com.acgn.service.storage.novel;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;

public interface NovelStorageService {

    String saveNovelRaw(MultipartFile file, Long novelId, String fileNameHint) throws IOException;

    boolean deleteNovelRaw(Long novelId) throws IOException;

    Path saveVolumeRawEpub(MultipartFile file, Long novelId, Long volumeId) throws IOException;

    Path extractEpub(Long novelId, Long volumeId, Path epubFile) throws IOException;

    Path resolveExtractRoot(Long novelId, Long volumeId);

    Path resolveExtractFile(Long novelId, Long volumeId, String relPath);

    boolean deleteNovelVolume(Long novelId, Long volumeId) throws IOException;

    void deleteNovelAll(Long novelId) throws IOException;
}
