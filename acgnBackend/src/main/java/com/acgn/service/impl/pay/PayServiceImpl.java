package com.acgn.service.impl.pay;

import com.acgn.config.AlipaySandboxProperties;
import com.acgn.entity.PayOrder;
import com.acgn.entity.VipPlan;
import com.acgn.entity.enums.PayBizType;
import com.acgn.entity.enums.PayChannel;
import com.acgn.entity.enums.PointsChangeType;
import com.acgn.mapper.PayOrderMapper;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.service.pay.PayService;
import com.acgn.service.points.PointsService;
import com.acgn.service.vip.VipService;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class PayServiceImpl implements PayService {

    private final PayOrderMapper payOrderMapper;
    private final VipPlanMapper vipPlanMapper;
    private final VipService vipService;
    private final PointsService pointsService;
    private final AlipaySandboxProperties alipaySandboxProperties;

    @Override
    public String createVipOrder(Long uid, Long vipPlanId) {
        Assert.notNull(uid, "用户ID不能为空");
        VipPlan plan = vipPlanMapper.selectById(vipPlanId);
        if (plan == null || plan.getStatus() == null || plan.getStatus() != 1) {
            throw new IllegalArgumentException("会员套餐不可用");
        }
        String orderNo = buildOrderNo("VIP");
        PayOrder order = new PayOrder();
        order.setOrderNo(orderNo);
        order.setUid(uid);
        order.setBizType(PayBizType.VIP.name());
        order.setBizId(vipPlanId);
        order.setAmountCent(plan.getPriceCent());
        order.setCurrency("CNY");
        order.setPayChannel(PayChannel.ALIPAY.name());
        order.setPayStatus(0);
        payOrderMapper.insert(order);
        return buildAlipayForm(orderNo, plan.getPriceCent(), "会员充值", "购买会员套餐");
    }

    @Override
    public String createPointsOrder(Long uid, int buyPoints) {
        Assert.isTrue(buyPoints > 0, "购买点数必须大于0");
        String orderNo = buildOrderNo("PTS");
        int priceCent = buyPoints; // 简单按 1 分 = 1 点
        PayOrder order = new PayOrder();
        order.setOrderNo(orderNo);
        order.setUid(uid);
        order.setBizType(PayBizType.POINTS.name());
        order.setBizId((long) buyPoints);
        order.setAmountCent(priceCent);
        order.setCurrency("CNY");
        order.setPayChannel(PayChannel.ALIPAY.name());
        order.setPayStatus(0);
        payOrderMapper.insert(order);
        return buildAlipayForm(orderNo, priceCent, "点数充值", "购买点数");
    }

    @Override
    @Transactional
    public void handleAlipayNotify(Map<String, String> params) {
        if (CollectionUtils.isEmpty(params)) {
            return;
        }
        String orderNo = params.get("out_trade_no");
        String tradeStatus = params.get("trade_status");
        String tradeNo = params.get("trade_no");

        if (!StringUtils.hasText(orderNo) || !StringUtils.hasText(tradeStatus)) {
            return;
        }
        if (!"TRADE_SUCCESS".equalsIgnoreCase(tradeStatus) && !"TRADE_FINISHED".equalsIgnoreCase(tradeStatus)) {
            return;
        }
        PayOrder order = payOrderMapper.selectByOrderNo(orderNo);
        if (order == null || order.getPayStatus() != 0) {
            return;
        }

        int updated = payOrderMapper.markPaid(order.getId(), 1, tradeNo);
        if (updated <= 0) {
            return;
        }
        if (PayBizType.VIP.name().equals(order.getBizType())) {
            vipService.openVip(order.getUid(), order.getBizId(), orderNo);
        } else if (PayBizType.POINTS.name().equals(order.getBizType())) {
            int buyPoints = order.getBizId() != null ? order.getBizId().intValue() : 0;
            pointsService.addPoints(order.getUid(), buyPoints, PointsChangeType.RECHARGE.getCode(), orderNo, null, "支付宝充值");
        }
    }

    @Override
    public Map<String, Object> getOrderDetail(String orderNo) {
        PayOrder order = payOrderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            return null;
        }
        Map<String, Object> map = new HashMap<>();
        map.put("orderNo", order.getOrderNo());
        map.put("status", order.getPayStatus());
        map.put("amountCent", order.getAmountCent());
        map.put("bizType", order.getBizType());
        map.put("bizId", order.getBizId());
        map.put("channel", order.getPayChannel());
        map.put("notifyTime", order.getNotifyTime());
        map.put("tradeNo", order.getAlipayTradeNo());
        return map;
    }

    private String buildOrderNo(String prefix) {
        return prefix + System.currentTimeMillis() + UUID.randomUUID().toString().replaceAll("-", "").substring(0, 6).toUpperCase();
    }

    private String buildAlipayForm(String orderNo, int amountCent, String subject, String body) {
        String gateway = alipaySandboxProperties.getGatewayUrl();
        String notify = alipaySandboxProperties.getNotifyUrl();
        String ret = alipaySandboxProperties.getReturnUrl();
        double amountYuan = amountCent / 100.0;

        StringBuilder sb = new StringBuilder();
        sb.append("<form id=\"alipaysubmit\" name=\"alipaysubmit\" action=\"")
                .append(gateway)
                .append("\" method=\"POST\">");
        appendInput(sb, "app_id", alipaySandboxProperties.getAppId());
        appendInput(sb, "method", "alipay.trade.page.pay");
        appendInput(sb, "charset", StandardCharsets.UTF_8.name());
        appendInput(sb, "sign_type", "RSA2");
        appendInput(sb, "timestamp", new Date().toString());
        appendInput(sb, "version", "1.0");
        appendInput(sb, "notify_url", notify);
        appendInput(sb, "return_url", ret);
        String bizContent = String.format("{\"out_trade_no\":\"%s\",\"product_code\":\"FAST_INSTANT_TRADE_PAY\",\"total_amount\":\"%.2f\",\"subject\":\"%s\",\"body\":\"%s\"}",
                orderNo, amountYuan, subject, body);
        appendInput(sb, "biz_content", bizContent);
        sb.append("<input type=\"submit\" value=\"立即支付\" style=\"display:none\"></form>");
        sb.append("<script>document.forms['alipaysubmit'].submit();</script>");
        return sb.toString();
    }

    private void appendInput(StringBuilder sb, String name, String value) {
        sb.append("<input type=\"hidden\" name=\"")
                .append(name)
                .append("\" value=\"")
                .append(value == null ? "" : value.replace("\"", "&quot;"))
                .append("\"/>");
    }
}
