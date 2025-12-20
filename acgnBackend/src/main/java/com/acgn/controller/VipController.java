package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.vip.VipStatusVO;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.VipPlanMapper;
import com.acgn.service.pay.PayService;
import com.acgn.service.vip.VipService;
import com.acgn.service.points.PointsService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/vip")
@RequiredArgsConstructor
public class VipController {

    private final VipService vipService;
    private final PayService payService;
    private final VipPlanMapper vipPlanMapper;
    private final LoginUserProvider loginUserProvider;
    private final PointsService pointsService;

    @GetMapping("/plans")
    public CustomResponse<List<VipPlan>> listPlans() {
        List<VipPlan> list = vipPlanMapper.selectEnabled();
        return CustomResponse.success(list);
    }

    @GetMapping("/status")
    public CustomResponse<VipStatusVO> status() {
        Long uid = loginUserProvider.getLoginUserId();
        VipStatusVO vo = new VipStatusVO();
        vo.setVip(vipService.isVip(uid));
        vo.setVipExpireTime(vipService.getVipExpireTime(uid));
        vo.setPointsBalance(pointsService.getBalance(uid));
        return CustomResponse.success(vo);
    }

    @PostMapping("/buy")
    public CustomResponse<String> buyVip(@RequestParam("planId") Long planId) {
        Long uid = loginUserProvider.getLoginUserId();
        String payForm = payService.createVipOrder(uid, planId);
        return CustomResponse.success(payForm);
    }

    @PostMapping("/points/buy")
    public CustomResponse<String> buyPoints(@RequestParam("points") Integer points) {
        Long uid = loginUserProvider.getLoginUserId();
        String payForm = payService.createPointsOrder(uid, points);
        return CustomResponse.success(payForm);
    }
}
