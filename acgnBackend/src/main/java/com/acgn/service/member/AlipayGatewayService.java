package com.acgn.service.member;

import com.alipay.api.response.AlipayTradeQueryResponse;
import java.util.Map;

public interface AlipayGatewayService {

    boolean isAvailable();

    String createPageForm(String orderNo, Integer amountCent, String subject);

    boolean verifyNotifySignature(Map<String, String> params);

    AlipayTradeQueryResponse queryTrade(String orderNo);
}

