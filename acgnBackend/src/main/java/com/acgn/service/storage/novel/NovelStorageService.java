package com.acgn.service.storage.novel;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface NovelStorageService {

    String saveNovelRaw(MultipartFile file, Long novelId, String fileNameHint) throws IOException;

    boolean deleteNovelRaw(Long novelId) throws IOException;
}
