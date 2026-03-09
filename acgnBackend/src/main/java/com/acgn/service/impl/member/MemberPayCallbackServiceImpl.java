package com.acgn.service.impl.member;

import com.acgn.config.AlipayProperties;
import com.acgn.entity.PayOrder;
import com.acgn.mapper.PayOrderMapper;
import com.acgn.service.member.AlipayGatewayService;
import com.acgn.service.member.MemberPayCallbackService;
import com.acgn.service.member.MemberPaySettlementService;
import com.acgn.vo.member.MemberPayReturnVO;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberPayCallbackServiceImpl implements MemberPayCallbackService {

    private static final String TRADE_SUCCESS = "TRADE_SUCCESS";
    private static final String TRADE_FINISHED = "TRADE_FINISHED";
    private static final String PAY_CHANNEL_ALIPAY = "ALIPAY";
    private static final String NOTIFY_SUCCESS = "success";
    private static final String NOTIFY_FAILURE = "failure";

    private final AlipayProperties alipayProperties;
    private final AlipayGatewayService alipayGatewayService;
    private final PayOrderMapper payOrderMapper;
    private final MemberPaySettlementService memberPaySettlementService;

    @Override
    public String handleAlipayNotify(Map<String, String> params) {
        try {
            if (!alipayGatewayService.isAvailable()) {
                log.warn("alipay notify ignored, channel not available");
                return NOTIFY_FAILURE;
            }
            if (params == null || params.isEmpty()) {
                log.warn("alipay notify ignored, empty params");
                return NOTIFY_FAILURE;
            }

            String orderNo = trim(params.get("out_trade_no"));
            String tradeStatus = trim(params.get("trade_status"));
            String tradeNo = trim(params.get("trade_no"));
            log.info("alipay notify received, orderNo={}, tradeNo={}, tradeStatus={}", orderNo, tradeNo, tradeStatus);

            if (!alipayGatewayService.verifyNotifySignature(params)) {
                log.warn("alipay notify signature verify failed, orderNo={}", orderNo);
                return NOTIFY_FAILURE;
            }
            if (!StringUtils.hasText(orderNo)) {
                log.warn("alipay notify missing order_no");
                return NOTIFY_FAILURE;
            }

            if (!TRADE_SUCCESS.equals(tradeStatus) && !TRADE_FINISHED.equals(tradeStatus)) {
                return NOTIFY_SUCCESS;
            }

            if (!isAppIdMatched(trim(params.get("app_id")))) {
                log.warn("alipay notify appId mismatch, orderNo={}", orderNo);
                return NOTIFY_FAILURE;
            }
            if (!isSellerMatched(trim(params.get("seller_id")))) {
                log.warn("alipay notify sellerId mismatch, orderNo={}", orderNo);
                return NOTIFY_FAILURE;
            }

            PayOrder order = findOrder(orderNo);
            if (order == null) {
                log.warn("alipay notify order not found, orderNo={}", orderNo);
                return NOTIFY_FAILURE;
            }
            if (!PAY_CHANNEL_ALIPAY.equalsIgnoreCase(trim(order.getPayChannel()))) {
                log.warn("alipay notify order channel mismatch, orderNo={}, channel={}", orderNo, order.getPayChannel());
                return NOTIFY_FAILURE;
            }

            Integer notifyAmountCent = parseAmountToCent(params.get("total_amount"));
            if (notifyAmountCent == null || !notifyAmountCent.equals(order.getAmountCent())) {
                log.warn(
                        "alipay notify amount mismatch, orderNo={}, notifyAmountCent={}, orderAmountCent={}",
                        orderNo, notifyAmountCent, order.getAmountCent()
                );
                return NOTIFY_FAILURE;
            }

            Date notifyTime = parseAlipayTime(params.get("notify_time"));
            boolean settled = memberPaySettlementService.settlePaidOrder(orderNo, tradeNo, notifyTime);
            if (!settled) {
                log.warn("alipay notify settle failed, orderNo={}", orderNo);
                return NOTIFY_FAILURE;
            }
            return NOTIFY_SUCCESS;
        } catch (Exception ex) {
            log.error("alipay notify exception", ex);
            return NOTIFY_FAILURE;
        }
    }

    @Override
    public MemberPayReturnVO parseReturnParams(Map<String, String> params) {
        MemberPayReturnVO vo = new MemberPayReturnVO();
        String orderNo = params == null ? null : trim(params.get("out_trade_no"));
        String tradeStatus = params == null ? null : trim(params.get("trade_status"));
        vo.setOrderNo(orderNo);
        vo.setTradeStatus(tradeStatus);

        if (TRADE_SUCCESS.equals(tradeStatus) || TRADE_FINISHED.equals(tradeStatus)) {
            vo.setMessage("支付成功，订单处理中");
        } else if ("TRADE_CLOSED".equals(tradeStatus)) {
            vo.setMessage("支付已关闭");
        } else {
            vo.setMessage("支付处理中");
        }
        return vo;
    }

    @Override
    public void repairOrderIfPaid(String orderNo) {
        if (!StringUtils.hasText(orderNo) || !alipayGatewayService.isAvailable()) {
            return;
        }
        try {
            AlipayTradeQueryResponse response = alipayGatewayService.queryTrade(orderNo);
            if (response == null || !response.isSuccess()) {
                return;
            }
            String tradeStatus = trim(response.getTradeStatus());
            if (!TRADE_SUCCESS.equals(tradeStatus) && !TRADE_FINISHED.equals(tradeStatus)) {
                return;
            }
            Integer amountCent = parseAmountToCent(response.getTotalAmount());
            PayOrder order = findOrder(orderNo);
            if (order == null || amountCent == null || !amountCent.equals(order.getAmountCent())) {
                return;
            }

            boolean settled = memberPaySettlementService.settlePaidOrder(
                    orderNo,
                    trim(response.getTradeNo()),
                    response.getSendPayDate()
            );
            if (settled) {
                log.info("repair order by alipay query success, orderNo={}", orderNo);
            }
        } catch (Exception ex) {
            log.warn("repair order by alipay query failed, orderNo={}", orderNo, ex);
        }
    }

    private PayOrder findOrder(String orderNo) {
        return payOrderMapper.selectOne(
                new LambdaQueryWrapper<PayOrder>()
                        .eq(PayOrder::getOrderNo, orderNo)
                        .last("limit 1")
        );
    }

    private boolean isAppIdMatched(String appId) {
        return StringUtils.hasText(appId) && appId.equals(alipayProperties.getAppId());
    }

    private boolean isSellerMatched(String sellerId) {
        if (!StringUtils.hasText(alipayProperties.getSellerId())) {
            return true;
        }
        return StringUtils.hasText(sellerId) && sellerId.equals(alipayProperties.getSellerId());
    }

    private Integer parseAmountToCent(String amountYuan) {
        if (!StringUtils.hasText(amountYuan)) {
            return null;
        }
        try {
            return new BigDecimal(amountYuan)
                    .multiply(BigDecimal.valueOf(100L))
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValueExact();
        } catch (Exception ex) {
            return null;
        }
    }

    private Date parseAlipayTime(String rawTime) {
        if (!StringUtils.hasText(rawTime)) {
            return new Date();
        }
        try {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(rawTime);
        } catch (ParseException ex) {
            return new Date();
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}

