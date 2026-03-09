package com.acgn.controller.admin;

import com.acgn.common.Result;
import com.acgn.dto.member.AdminPayOrderQueryDTO;
import com.acgn.service.member.MemberOrderService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.member.AdminPayOrderDetailVO;
import com.acgn.vo.member.AdminPayOrderListItemVO;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/pay/orders")
@PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
public class AdminPayOrderController {

    private final MemberOrderService memberOrderService;

    @GetMapping
    public Result<PageResponse<AdminPayOrderListItemVO>> page(@Valid AdminPayOrderQueryDTO queryDTO) {
        log.info(
                "admin pay order query, page={}, size={}, orderNo={}, uid={}, payStatus={}, payChannel={}, bizType={}",
                queryDTO.getPage(),
                queryDTO.getSize(),
                queryDTO.getOrderNo(),
                queryDTO.getUid(),
                queryDTO.getPayStatus(),
                queryDTO.getPayChannel(),
                queryDTO.getBizType()
        );
        // extension point: admin operation log can be recorded here.
        return Result.success(memberOrderService.pageAdminOrders(queryDTO));
    }

    @GetMapping("/{orderNo}")
    public Result<AdminPayOrderDetailVO> detail(
            @PathVariable @NotBlank(message = "orderNo cannot be blank") String orderNo) {
        return Result.success(memberOrderService.getAdminOrder(orderNo));
    }
}

