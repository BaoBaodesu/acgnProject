package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.entity.PayOrder;
import com.acgn.mapper.PayOrderMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/pay/order")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPayOrderController {

    private final PayOrderMapper payOrderMapper;

    @GetMapping("/list")
    public CustomResponse<Page<PayOrder>> list(@RequestParam(defaultValue = "1") long pageNum,
                                               @RequestParam(defaultValue = "10") long pageSize,
                                               @RequestParam(required = false) String bizType,
                                               @RequestParam(required = false) Integer payStatus) {
        LambdaQueryWrapper<PayOrder> wrapper = new LambdaQueryWrapper<>();
        if (bizType != null) {
            wrapper.eq(PayOrder::getBizType, bizType);
        }
        if (payStatus != null) {
            wrapper.eq(PayOrder::getPayStatus, payStatus);
        }
        wrapper.orderByDesc(PayOrder::getCreateTime);
        Page<PayOrder> page = new Page<>(pageNum, pageSize);
        Page<PayOrder> result = payOrderMapper.selectPage(page, wrapper);
        return CustomResponse.success(result);
    }
}
