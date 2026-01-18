package com.acgn.service.storage.oss;

import java.io.InputStream;

public interface OssStorageService {
    void put(InputStream in, long size, String contentType, String objectKey);

    String presignGetUrl(String objectKey, int expireSeconds);

    String presignDownloadUrl(String objectKey, String downloadFilename, int expireSeconds);

    void delete(String objectKey);
}
