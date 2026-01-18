package com.acgn.service.storage.oss.impl;

import com.acgn.config.OssProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.OSS;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ObjectMetadata;
import org.springframework.stereotype.Service;

import java.net.URL;
import java.util.Date;

@Service
public class OssStorageServiceImpl implements OssStorageService {

    private final OSS oss;
    private final OssProperties props;

    public OssStorageServiceImpl(OSS oss, OssProperties props) {
        this.oss = oss;
        this.props = props;
    }

    @Override
    public void put(java.io.InputStream in, long size, String contentType, String objectKey) {
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentLength(size);
        if (contentType != null && !contentType.isEmpty()) {
            meta.setContentType(contentType);
        }
        oss.putObject(props.getBucketName(), objectKey, in, meta);
    }

    @Override
    public String presignGetUrl(String objectKey, int expireSeconds) {
        Date expiration = new Date(System.currentTimeMillis() + expireSeconds * 1000L);
        URL url = oss.generatePresignedUrl(props.getBucketName(), objectKey, expiration);
        return url.toString();
    }

    @Override
    public String presignDownloadUrl(String objectKey, String downloadFilename, int expireSeconds) {
        Date expiration = new Date(System.currentTimeMillis() + expireSeconds * 1000L);

        GeneratePresignedUrlRequest req = new GeneratePresignedUrlRequest(props.getBucketName(), objectKey, HttpMethod.GET);
        req.setExpiration(expiration);

        // 指定下载时的文件名：response-content-disposition 参数
        req.addQueryParameter("response-content-disposition",
                "attachment; filename=\"" + downloadFilename + "\"");

        URL url = oss.generatePresignedUrl(req);
        return url.toString();
    }

    @Override
    public void delete(String objectKey) {
        oss.deleteObject(props.getBucketName(), objectKey);
    }
}
