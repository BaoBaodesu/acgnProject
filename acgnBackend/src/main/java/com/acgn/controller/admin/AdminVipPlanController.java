package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.entity.VipPlan;
import com.acgn.mapper.VipPlanMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/vip/plan")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminVipPlanController {

    private final VipPlanMapper vipPlanMapper;

    @GetMapping("/list")
    public CustomResponse<Page<VipPlan>> list(@RequestParam(defaultValue = "1") long pageNum,
                                              @RequestParam(defaultValue = "10") long pageSize,
                                              @RequestParam(required = false) Integer status) {
        Page<VipPlan> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<VipPlan> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(VipPlan::getStatus, status);
        }
        Page<VipPlan> result = vipPlanMapper.selectPage(page, wrapper);
        return CustomResponse.success(result);
    }

    @PostMapping("/create")
    public CustomResponse<Long> create(@RequestBody VipPlan plan) {
        vipPlanMapper.insert(plan);
        return CustomResponse.success(plan.getId());
    }

    @PutMapping("/update/{id}")
    public CustomResponse<Boolean> update(@PathVariable Long id, @RequestBody VipPlan plan) {
        plan.setId(id);
        int rows = vipPlanMapper.updateById(plan);
        return CustomResponse.success(rows > 0);
    }

    @DeleteMapping("/delete/{id}")
    public CustomResponse<Boolean> delete(@PathVariable Long id) {
        int rows = vipPlanMapper.deleteById(id);
        return CustomResponse.success(rows > 0);
    }
}
