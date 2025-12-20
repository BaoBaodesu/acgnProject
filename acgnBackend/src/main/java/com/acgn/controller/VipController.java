package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.vip.VipStatusVO;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.service.pay.PayService;
import com.acgn.service.points.PointsService;
import com.acgn.service.vip.VipService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/vip")
@RequiredArgsConstructor
public class VipController {

    private final VipService vipService;
    private final PointsService pointsService;
    private final PayService payService;
    private final VipPlanMapper vipPlanMapper;
    private final LoginUserProvider loginUserProvider;

    @GetMapping("/plans")
    public CustomResponse<List<VipPlan>> listPlans() {
        return CustomResponse.success(vipPlanMapper.selectEnabled());
    }

    @GetMapping("/status")
    public CustomResponse<VipStatusVO> status() {
        Long uid = loginUserProvider.getCurrentUserId();
        VipStatusVO vo = new VipStatusVO();
        vo.setVip(vipService.isVip(uid));
        vo.setVipExpireTime(vipService.getVipExpireTime(uid));
        vo.setPointsBalance(pointsService.getBalance(uid));
        return CustomResponse.success(vo);
    }

    @PostMapping("/buy")
    public CustomResponse<String> buyVip(@RequestParam("planId") Long planId) {
        Long uid = loginUserProvider.getCurrentUserId();
        String formHtml = payService.createVipOrder(uid, planId);
        return CustomResponse.success(formHtml);
    }

    @PostMapping("/points/buy")
    public CustomResponse<String> buyPoints(@RequestParam("points") Integer points) {
        if (points == null || points <= 0) {
            return CustomResponse.error("购买点数必须大于0");
        }
        Long uid = loginUserProvider.getCurrentUserId();
        String formHtml = payService.createPointsOrder(uid, points);
        return CustomResponse.success(formHtml);
    }
}
