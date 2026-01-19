package com.acgn.service.storage.support;

import com.acgn.config.OssProperties;
import org.springframework.stereotype.Component;

@Component
public class OssKeyResolver {

    private final OssProperties props;

    public OssKeyResolver(OssProperties props) {
        this.props = props;
    }

    /**
     * 生成 OSS objectKey，沿用 file.upload.* 的目录结构，并处理 prefix 去重
     * 例：prefix=FileData/，dir=FileData/images/assets/，filename=a.png
     * 结果：FileData/images/assets/a.png（不会双 FileData）
     */
    public String join(String dirFromFileUpload, String filename) {
        String p = safe(props.getPrefix());
        String d = safe(dirFromFileUpload);

        p = trimSlash(p);
        d = trimSlash(d);

        String base;
        if (!p.isEmpty() && d.startsWith(p)) {
            base = d;
        } else if (!p.isEmpty()) {
            base = p + "/" + d;
        } else {
            base = d;
        }

        base = trimSlash(base);
        return base.isEmpty() ? filename : (base + "/" + filename);
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    private String trimSlash(String s) {
        while (s.startsWith("/")) s = s.substring(1);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }
}
