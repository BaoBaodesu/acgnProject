package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.entity.PayOrder;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.PayOrderMapper;
import com.acgn.mapper.VipPlanMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/vip")
@RequiredArgsConstructor
public class VipAdminController {

    private final VipPlanMapper vipPlanMapper;
    private final PayOrderMapper payOrderMapper;

    @GetMapping("/plans")
    public CustomResponse<List<VipPlan>> listPlans() {
        return CustomResponse.success(vipPlanMapper.selectList(null));
    }

    @PostMapping("/plans")
    public CustomResponse<VipPlan> createPlan(@RequestBody VipPlan plan) {
        plan.setId(null);
        vipPlanMapper.insert(plan);
        return CustomResponse.success(plan);
    }

    @PutMapping("/plans/{id}")
    public CustomResponse<VipPlan> updatePlan(@PathVariable("id") Long id, @RequestBody VipPlan plan) {
        plan.setId(id);
        vipPlanMapper.updateById(plan);
        return CustomResponse.success(plan);
    }

    @DeleteMapping("/plans/{id}")
    public CustomResponse<Void> deletePlan(@PathVariable("id") Long id) {
        vipPlanMapper.deleteById(id);
        return CustomResponse.success();
    }

    @GetMapping("/orders")
    public CustomResponse<IPage<PayOrder>> pageOrders(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "20") long pageSize,
            @RequestParam(value = "bizType", required = false) String bizType,
            @RequestParam(value = "payStatus", required = false) Integer payStatus
    ) {
        Page<PayOrder> page = new Page<>(pageNum, pageSize);
        IPage<PayOrder> result = payOrderMapper.pageOrders(page, bizType, payStatus);
        return CustomResponse.success(result);
    }
}
