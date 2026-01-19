package com.acgn.service.storage.oss;

import java.io.InputStream;

public interface OssStorageService {

    /**
     * 上传文件到 OSS，返回 objectKey（建议入库用这个）
     */
    String upload(InputStream in, long size, String originalFilename, String contentType, String objectKey);

    /**
     * 生成临时访问 URL（bucket 私有时用于预览/下载测试）
     */
    String presignGetUrl(String objectKey, int expireSeconds);

    /**
     * 生成附件下载用的临时 URL（response-content-disposition）
     */
    String presignDownloadUrl(String objectKey, String downloadFilename, int expireSeconds);

    /**
     * 覆盖更新（同 key 再 put 一次）
     */
    String overwrite(InputStream in, long size, String contentType, String objectKey);

    /**
     * 删除对象（可选，用于测试清理）
     */
    void delete(String objectKey);
}
