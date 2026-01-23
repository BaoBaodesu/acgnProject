package com.acgn.service.storage.oss.impl;

import com.acgn.config.OssProperties;
import com.acgn.service.storage.oss.OssStorageService;
import com.aliyun.oss.OSS;
import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ObjectMetadata;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.io.UnsupportedEncodingException;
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
        String encodedFilename = encodeDownloadFilename(downloadFilename);
        req.addQueryParameter("response-content-disposition",
                "attachment; filename=\"" + encodedFilename + "\"; filename*=UTF-8''" + encodedFilename);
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

    private String encodeDownloadFilename(String downloadFilename) {
        if (downloadFilename == null || downloadFilename.isEmpty()) {
            return "download";
        }
        try {
            return URLEncoder.encode(downloadFilename, StandardCharsets.UTF_8.name())
                    .replace("+", "%20");
        } catch (UnsupportedEncodingException ex) {
            return downloadFilename;
        }
    }
}
