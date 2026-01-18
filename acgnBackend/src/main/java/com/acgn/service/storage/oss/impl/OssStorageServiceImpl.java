package com.acgn.service.storage.oss.impl;

import com.acgn.config.OssProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.aliyun.oss.OSS;
import com.aliyun.oss.model.ObjectMetadata;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URL;
import java.util.Date;
import java.util.UUID;

@Service
public class OssStorageServiceImpl implements OssStorageService {

    private final OSS oss;
    private final OssProperties props;

    public OssStorageServiceImpl(OSS oss, OssProperties props) {
        this.oss = oss;
        this.props = props;
    }

    @Override
    public String upload(InputStream in, long size, String originalFilename, String contentType) {
        String ext = "";
        if (originalFilename != null) {
            int idx = originalFilename.lastIndexOf('.');
            if (idx >= 0) ext = originalFilename.substring(idx);
        }

        String prefix = props.getPrefix() == null ? "" : props.getPrefix();
        String objectKey = prefix + "test/" + UUID.randomUUID().toString().replace("-", "") + ext;

        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentLength(size);
        if (contentType != null && !contentType.isEmpty()) {
            meta.setContentType(contentType);
        }

        // putObject(bucket, objectKey, inputStream, metadata)
        oss.putObject(props.getBucketName(), objectKey, in, meta);

        // 建议返回 objectKey，便于你入库；需要 URL 时用 presignGetUrl 或 baseUrl 拼接
        return objectKey;
    }

    @Override
    public String presignGetUrl(String objectKey, int expireSeconds) {
        Date expiration = new Date(System.currentTimeMillis() + expireSeconds * 1000L);
        URL url = oss.generatePresignedUrl(props.getBucketName(), objectKey, expiration);
        return url.toString();
    }

    @Override
    public void delete(String objectKey) {
        oss.deleteObject(props.getBucketName(), objectKey);
    }
}