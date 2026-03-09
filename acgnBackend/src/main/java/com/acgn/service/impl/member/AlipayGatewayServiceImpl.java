package com.acgn.service.impl.member;

import com.acgn.config.AlipayProperties;
import com.acgn.service.member.AlipayGatewayService;
import com.alipay.api.AlipayClient;
import com.alipay.api.DefaultAlipayClient;
import com.alipay.api.domain.AlipayTradePagePayModel;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradePagePayResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlipayGatewayServiceImpl implements AlipayGatewayService {

    private static final String PRODUCT_CODE_PC = "FAST_INSTANT_TRADE_PAY";

    private final AlipayProperties alipayProperties;

    @Override
    public boolean isAvailable() {
        return alipayProperties.isAvailable();
    }

    @Override
    public String createPageForm(String orderNo, Integer amountCent, String subject) {
        if (!isAvailable()) {
            throw new IllegalStateException("支付宝支付未开启或配置不完整");
        }
        try {
            AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
            AlipayTradePagePayModel model = new AlipayTradePagePayModel();
            model.setOutTradeNo(orderNo);
            model.setTotalAmount(toYuan(amountCent));
            model.setSubject(subject);
            model.setProductCode(PRODUCT_CODE_PC);
            request.setBizModel(model);
            request.setNotifyUrl(alipayProperties.getNotifyUrl());
            request.setReturnUrl(alipayProperties.getReturnUrl());

            AlipayTradePagePayResponse response = createClient().pageExecute(request);
            String body = response == null ? null : response.getBody();
            if (!StringUtils.hasText(body)) {
                throw new IllegalStateException("支付宝支付表单生成失败");
            }
            return body;
        } catch (Exception ex) {
            throw new RuntimeException("支付宝下单失败", ex);
        }
    }

    @Override
    public boolean verifyNotifySignature(Map<String, String> params) {
        if (!isAvailable()) {
            return false;
        }
        try {
            return AlipaySignature.rsaCheckV1(
                    params,
                    alipayProperties.getAlipayPublicKey(),
                    alipayProperties.getCharset(),
                    alipayProperties.getSignType()
            );
        } catch (Exception ex) {
            log.warn("alipay notify sign verify exception", ex);
            return false;
        }
    }

    @Override
    public AlipayTradeQueryResponse queryTrade(String orderNo) {
        if (!isAvailable()) {
            throw new IllegalStateException("支付宝支付未开启或配置不完整");
        }
        try {
            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            request.setBizContent("{\"out_trade_no\":\"" + orderNo + "\"}");
            return createClient().execute(request);
        } catch (Exception ex) {
            throw new RuntimeException("支付宝订单查询失败", ex);
        }
    }

    private AlipayClient createClient() {
        return new DefaultAlipayClient(
                alipayProperties.getGateway(),
                alipayProperties.getAppId(),
                alipayProperties.getPrivateKey(),
                "json",
                alipayProperties.getCharset(),
                alipayProperties.getAlipayPublicKey(),
                alipayProperties.getSignType()
        );
    }

    private String toYuan(Integer amountCent) {
        BigDecimal yuan = BigDecimal.valueOf(amountCent == null ? 0 : amountCent)
                .divide(BigDecimal.valueOf(100L), 2, RoundingMode.HALF_UP);
        return yuan.toPlainString();
    }
}

