package com.acgn.service.storage.comic;

import java.io.IOException;
import java.nio.file.Path;

public interface ComicArchiveExtractor {

    ArchiveExtractionResult extract(Path archiveFile,
                                    Path chapterDir,
                                    Long contentId,
                                    Integer chapterNo,
                                    Long chapterId,
                                    String comicTitle,
                                    String chapterTitle,
                                    boolean overwrite) throws IOException;
}
