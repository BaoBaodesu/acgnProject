package com.acgn.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Data
@Component
@ConfigurationProperties(prefix = "payment.alipay")
public class AlipayProperties {

    /**
     * 支付总开关，默认关闭，避免未配置沙箱时运行报错
     */
    private boolean enabled = false;

    /**
     * 是否沙箱环境，仅做标记展示
     */
    private boolean sandbox = true;

    private String appId;
    private String privateKey;
    private String alipayPublicKey;
    private String gateway = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";
    private String notifyUrl;
    private String returnUrl;

    /**
     * 可选，若配置则参与回调商户信息校验
     */
    private String sellerId;

    /**
     * 默认 RSA2
     */
    private String signType = "RSA2";

    /**
     * 默认 UTF-8
     */
    private String charset = "UTF-8";

    /**
     * 同步回跳后可选跳转到前端结果页，例：http://localhost:5173/member/pay-result
     */
    private String resultPageUrl;

    public boolean isConfigured() {
        return StringUtils.hasText(appId)
                && StringUtils.hasText(privateKey)
                && StringUtils.hasText(alipayPublicKey)
                && StringUtils.hasText(gateway)
                && StringUtils.hasText(notifyUrl)
                && StringUtils.hasText(returnUrl);
    }

    public boolean isAvailable() {
        return enabled && isConfigured();
    }
}

