package com.acgn.service.impl.member;

import com.acgn.dto.member.VipPlanSaveDTO;
import com.acgn.entity.User;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.UserMapper;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.service.member.AlipayGatewayService;
import com.acgn.service.member.MemberService;
import com.acgn.service.portal.PortalConfigService;
import com.acgn.vo.member.MemberMeVO;
import com.acgn.vo.member.MemberPrivilegeConfigVO;
import com.acgn.vo.member.PaymentChannelConfigVO;
import com.acgn.vo.member.PaymentChannelOptionVO;
import com.acgn.vo.member.VipPlanVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private static final String KEY_MEMBER_PRIVILEGE_CONFIG = "member_privilege_config";
    private static final String KEY_PAYMENT_CHANNEL_CONFIG = "payment_channel_config";

    private final UserMapper userMapper;
    private final VipPlanMapper vipPlanMapper;
    private final PortalConfigService portalConfigService;
    private final AlipayGatewayService alipayGatewayService;
    private final ObjectMapper objectMapper;

    @Override
    public MemberMeVO getMemberMe(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new NoSuchElementException("\u7528\u6237\u4E0D\u5B58\u5728");
        }

        Integer vip = Optional.ofNullable(user.getVip()).orElse(0);
        Date vipExpireTime = user.getVipExpireTime();
        boolean vipActive = vip == 1 && (vipExpireTime == null || vipExpireTime.after(new Date()));

        MemberMeVO vo = new MemberMeVO();
        vo.setVip(vip);
        vo.setVipActive(vipActive);
        vo.setVipExpireTime(vipExpireTime);
        vo.setPointsBalance(Optional.ofNullable(user.getPointsBalance()).orElse(0));
        vo.setPrivilegeConfig(getMemberPrivilegeConfig());
        vo.setPaymentChannelConfig(getPaymentChannelConfig());
        return vo;
    }

    @Override
    public MemberPrivilegeConfigVO getMemberPrivilegeConfig() {
        return loadMemberPrivilegeConfig();
    }

    @Override
    public PaymentChannelConfigVO getPaymentChannelConfig() {
        return loadPaymentChannelConfig();
    }

    @Override
    public List<VipPlanVO> listActivePlans() {
        LambdaQueryWrapper<VipPlan> wrapper = new LambdaQueryWrapper<VipPlan>()
                .eq(VipPlan::getStatus, 1)
                .orderByAsc(VipPlan::getDurationDays)
                .orderByAsc(VipPlan::getId);
        return vipPlanMapper.selectList(wrapper).stream().map(this::toVipPlanVO).collect(Collectors.toList());
    }

    @Override
    public List<VipPlanVO> listAllPlans() {
        LambdaQueryWrapper<VipPlan> wrapper = new LambdaQueryWrapper<VipPlan>()
                .orderByAsc(VipPlan::getDurationDays)
                .orderByAsc(VipPlan::getId);
        return vipPlanMapper.selectList(wrapper).stream().map(this::toVipPlanVO).collect(Collectors.toList());
    }

    @Override
    public Long createPlan(VipPlanSaveDTO dto) {
        String code = normalizeRequiredText(dto.getCode(), "\u5957\u9910\u7F16\u7801\u4E0D\u80FD\u4E3A\u7A7A");
        ensureUniqueCode(code, null);

        VipPlan entity = new VipPlan();
        entity.setCode(code);
        entity.setName(normalizeRequiredText(dto.getName(), "\u5957\u9910\u540D\u79F0\u4E0D\u80FD\u4E3A\u7A7A"));
        entity.setDurationDays(dto.getDurationDays());
        entity.setPriceCent(dto.getPriceCent());
        entity.setBonusPoints(dto.getBonusPoints());
        entity.setStatus(dto.getStatus());
        vipPlanMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public void updatePlan(Long id, VipPlanSaveDTO dto) {
        VipPlan existing = getRequiredPlan(id);
        String code = normalizeRequiredText(dto.getCode(), "\u5957\u9910\u7F16\u7801\u4E0D\u80FD\u4E3A\u7A7A");
        ensureUniqueCode(code, id);

        existing.setCode(code);
        existing.setName(normalizeRequiredText(dto.getName(), "\u5957\u9910\u540D\u79F0\u4E0D\u80FD\u4E3A\u7A7A"));
        existing.setDurationDays(dto.getDurationDays());
        existing.setPriceCent(dto.getPriceCent());
        existing.setBonusPoints(dto.getBonusPoints());
        existing.setStatus(dto.getStatus());
        vipPlanMapper.updateById(existing);
    }

    @Override
    public void updatePlanStatus(Long id, Integer status) {
        VipPlan existing = getRequiredPlan(id);
        existing.setStatus(status);
        vipPlanMapper.updateById(existing);
    }

    private VipPlan getRequiredPlan(Long id) {
        VipPlan existing = vipPlanMapper.selectById(id);
        if (existing == null) {
            throw new NoSuchElementException("\u5957\u9910\u4E0D\u5B58\u5728");
        }
        return existing;
    }

    private void ensureUniqueCode(String code, Long currentId) {
        LambdaQueryWrapper<VipPlan> wrapper = new LambdaQueryWrapper<VipPlan>()
                .eq(VipPlan::getCode, code);
        if (currentId != null) {
            wrapper.ne(VipPlan::getId, currentId);
        }
        VipPlan found = vipPlanMapper.selectOne(wrapper);
        if (found != null) {
            throw new IllegalArgumentException("\u5957\u9910\u7F16\u7801\u5DF2\u5B58\u5728");
        }
    }

    private String normalizeRequiredText(String text, String message) {
        String normalized = text == null ? null : text.trim();
        if (!StringUtils.hasText(normalized)) {
            throw new IllegalArgumentException(message);
        }
        return normalized;
    }

    private MemberPrivilegeConfigVO loadMemberPrivilegeConfig() {
        MemberPrivilegeConfigVO config = readConfig(
                KEY_MEMBER_PRIVILEGE_CONFIG,
                MemberPrivilegeConfigVO.class,
                this::defaultMemberPrivilegeConfig
        );
        return normalizeMemberPrivilegeConfig(config);
    }

    private PaymentChannelConfigVO loadPaymentChannelConfig() {
        PaymentChannelConfigVO config = readConfig(
                KEY_PAYMENT_CHANNEL_CONFIG,
                PaymentChannelConfigVO.class,
                this::defaultPaymentChannelConfig
        );
        return normalizePaymentChannelConfig(config);
    }

    private <T> T readConfig(String key, Class<T> clazz, Supplier<T> defaultSupplier) {
        Optional<String> valueOpt = portalConfigService.getConfigValue(key);
        if (!valueOpt.isPresent() || !StringUtils.hasText(valueOpt.get())) {
            return defaultSupplier.get();
        }
        try {
            return objectMapper.readValue(valueOpt.get(), clazz);
        } catch (Exception ex) {
            log.warn("parse portal config failed, key={}", key, ex);
            return defaultSupplier.get();
        }
    }

    private MemberPrivilegeConfigVO normalizeMemberPrivilegeConfig(MemberPrivilegeConfigVO raw) {
        MemberPrivilegeConfigVO normalized = raw == null ? defaultMemberPrivilegeConfig() : raw;
        if (!StringUtils.hasText(normalized.getTitle())) {
            normalized.setTitle("\u4F1A\u5458\u6743\u76CA");
        }
        if (!StringUtils.hasText(normalized.getSubtitle())) {
            normalized.setSubtitle("\u5F00\u901A\u4F1A\u5458\u540E\u53EF\u89E3\u9501\u4EE5\u4E0B\u6743\u76CA");
        }
        if (CollectionUtils.isEmpty(normalized.getItems())) {
            normalized.setItems(defaultMemberPrivilegeItems());
        } else {
            normalized.setItems(new ArrayList<>(normalized.getItems()));
        }
        return normalized;
    }

    private PaymentChannelConfigVO normalizePaymentChannelConfig(PaymentChannelConfigVO raw) {
        PaymentChannelConfigVO normalized = raw == null ? defaultPaymentChannelConfig() : raw;
        if (normalized.getAlipay() == null) {
            normalized.setAlipay(defaultAlipayOption());
        } else {
            normalized.setAlipay(normalizeChannelOption(normalized.getAlipay(), defaultAlipayOption()));
        }
        applyAlipayAvailability(normalized.getAlipay());

        if (normalized.getWechat() == null) {
            normalized.setWechat(defaultWechatOption());
        } else {
            normalized.setWechat(normalizeChannelOption(normalized.getWechat(), defaultWechatOption()));
        }
        return normalized;
    }

    private void applyAlipayAvailability(PaymentChannelOptionVO alipayOption) {
        if (alipayOption == null) {
            return;
        }
        boolean available = alipayGatewayService.isAvailable();
        if (available) {
            alipayOption.setEnabled(true);
            alipayOption.setAvailable(true);
            if (!StringUtils.hasText(alipayOption.getTip())) {
                alipayOption.setTip("\u63A8\u8350\u4F7F\u7528\u652F\u4ED8\u5B9D\u5B8C\u6210\u652F\u4ED8");
            }
            return;
        }
        alipayOption.setEnabled(false);
        alipayOption.setAvailable(false);
        if (!StringUtils.hasText(alipayOption.getTip())) {
            alipayOption.setTip("\u6682\u672A\u5F00\u653E");
        }
    }

    private PaymentChannelOptionVO normalizeChannelOption(PaymentChannelOptionVO current, PaymentChannelOptionVO fallback) {
        PaymentChannelOptionVO option = current == null ? fallback : current;
        if (!StringUtils.hasText(option.getLabel())) {
            option.setLabel(fallback.getLabel());
        }
        if (option.getEnabled() == null) {
            option.setEnabled(fallback.getEnabled());
        }
        if (option.getAvailable() == null) {
            option.setAvailable(fallback.getAvailable());
        }
        if (!StringUtils.hasText(option.getTip())) {
            option.setTip(fallback.getTip());
        }
        return option;
    }

    private MemberPrivilegeConfigVO defaultMemberPrivilegeConfig() {
        MemberPrivilegeConfigVO config = new MemberPrivilegeConfigVO();
        config.setTitle("\u4F1A\u5458\u6743\u76CA");
        config.setSubtitle("\u5F00\u901A\u4F1A\u5458\u540E\u53EF\u89E3\u9501\u4EE5\u4E0B\u6743\u76CA");
        config.setItems(defaultMemberPrivilegeItems());
        return config;
    }

    private List<String> defaultMemberPrivilegeItems() {
        return Arrays.asList(
                "\u7AD9\u5185\u4F1A\u5458\u8EAB\u4EFD\u6807\u8BC6",
                "\u90E8\u5206\u5185\u5BB9\u4F18\u5148\u89E3\u9501",
                "\u4F1A\u5458\u4E13\u5C5E\u6D3B\u52A8\u8D44\u683C",
                "\u5F00\u901A\u8D60\u9001\u70B9\u6570"
        );
    }

    private PaymentChannelConfigVO defaultPaymentChannelConfig() {
        PaymentChannelConfigVO config = new PaymentChannelConfigVO();
        config.setAlipay(defaultAlipayOption());
        config.setWechat(defaultWechatOption());
        return config;
    }

    private PaymentChannelOptionVO defaultAlipayOption() {
        PaymentChannelOptionVO option = new PaymentChannelOptionVO();
        boolean available = alipayGatewayService.isAvailable();
        option.setLabel("\u652F\u4ED8\u5B9D");
        option.setEnabled(available);
        option.setAvailable(available);
        option.setTip(available
                ? "\u63A8\u8350\u4F7F\u7528\u652F\u4ED8\u5B9D\u5B8C\u6210\u652F\u4ED8"
                : "\u6682\u672A\u5F00\u653E");
        return option;
    }

    private PaymentChannelOptionVO defaultWechatOption() {
        PaymentChannelOptionVO option = new PaymentChannelOptionVO();
        option.setLabel("\u5FAE\u4FE1\u652F\u4ED8");
        option.setEnabled(true);
        option.setAvailable(false);
        option.setTip("\u656C\u8BF7\u671F\u5F85");
        return option;
    }

    private VipPlanVO toVipPlanVO(VipPlan plan) {
        VipPlanVO vo = new VipPlanVO();
        vo.setId(plan.getId());
        vo.setCode(plan.getCode());
        vo.setName(plan.getName());
        vo.setDurationDays(plan.getDurationDays());
        vo.setPriceCent(plan.getPriceCent());
        vo.setBonusPoints(plan.getBonusPoints());
        vo.setStatus(plan.getStatus());
        vo.setCreateTime(plan.getCreateTime());
        vo.setUpdateTime(plan.getUpdateTime());
        return vo;
    }
}