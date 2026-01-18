package com.acgn.service.storage.support;

import com.acgn.config.OssProperties;
import org.springframework.stereotype.Component;

@Component
public class OssKeyResolver {

    private final OssProperties props;

    public OssKeyResolver(OssProperties props) {
        this.props = props;
    }

    // dirFromFileUpload: 例如 FileData/images/covers/
    // filename: 例如 a.png
    public String join(String dirFromFileUpload, String filename) {
        String p = trimSlash(safe(props.getPrefix()));
        String d = trimSlash(safe(dirFromFileUpload));

        // 去重：file.upload.* 已经以 prefix 开头，就不要重复拼 prefix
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
