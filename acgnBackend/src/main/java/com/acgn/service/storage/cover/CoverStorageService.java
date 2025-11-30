package com.acgn.service.storage.cover;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface CoverStorageService {

    String saveCover(MultipartFile file, String category, Long contentId, String fileNameHint) throws IOException;

    boolean deleteCoverByUrl(String coverUrl);
}
