package com.acgn.service.storage.local;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

public interface LocalStorageService {

    /**
     * Save a file into local storage and return the relative path.
     */
    String save(MultipartFile file, String bizDir, String filename) throws IOException;

    /**
     * Save a file without creating a date directory.
     */
    String saveWithoutDate(MultipartFile file, String bizDir, String filename) throws IOException;

    /**
     * Open a file stream by relative path.
     */
    InputStream open(String relativePath) throws IOException;

    /**
     * Delete a file by relative path.
     */
    void delete(String relativePath) throws IOException;

    /**
     * Replace an existing file with a new one.
     */
    String replace(MultipartFile file, String oldRelativePath, String bizDir, String filename) throws IOException;
}
