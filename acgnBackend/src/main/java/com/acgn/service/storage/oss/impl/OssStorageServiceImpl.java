package com.acgn.service.storage.oss.impl;

import com.acgn.config.OssProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.aliyun.oss.OSS;
import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ObjectMetadata;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
    public String upload(InputStream in, long size, String originalFilename, String contentType, String objectKey) {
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
    public String presignDownloadUrl(String objectKey, String downloadFilename, int expireSeconds) {
        Date expiration = new Date(System.currentTimeMillis() + expireSeconds * 1000L);

        GeneratePresignedUrlRequest req =
                new GeneratePresignedUrlRequest(props.getBucketName(), objectKey, HttpMethod.GET);
        req.setExpiration(expiration);
        String safeFilename = downloadFilename == null || downloadFilename.trim().isEmpty()
                ? "video.mp4"
                : downloadFilename.trim();
        String asciiFallback = safeFilename.replaceAll("[^\\x20-\\x7E]", "_");
        if (asciiFallback.isEmpty()) {
            asciiFallback = "video.mp4";
        }
        String encoded = URLEncoder.encode(safeFilename, StandardCharsets.UTF_8)
                .replace("+", "%20");
        String disposition = "attachment; filename=\"" + asciiFallback + "\"; filename*=UTF-8''" + encoded;
        req.addQueryParameter("response-content-disposition", disposition);
        URL url = oss.generatePresignedUrl(req);
        return url.toString();
    }

    @Override
    public String overwrite(InputStream in, long size, String contentType, String objectKey) {
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentLength(size);
        if (contentType != null && !contentType.isEmpty()) {
            meta.setContentType(contentType);
        }
        // OSS 同名对象默认覆盖，用于“修改/更新文件”
        oss.putObject(props.getBucketName(), objectKey, in, meta);
        return objectKey;
    }

    @Override
    public void delete(String objectKey) {
        oss.deleteObject(props.getBucketName(), objectKey);
    }
}
