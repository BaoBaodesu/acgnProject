package com.acgn.controller;

import com.acgn.common.LoginUserProvider;
import com.acgn.common.Result;
import com.acgn.dto.member.MemberMyOrderQueryDTO;
import com.acgn.dto.member.MemberOrderCreateDTO;
import com.acgn.service.member.MemberOrderService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.member.MemberOrderCreateVO;
import com.acgn.vo.member.MemberOrderDetailVO;
import com.acgn.vo.member.MemberOrderListItemVO;
import java.util.Map;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/member")
public class MemberOrderController {

    private final MemberOrderService memberOrderService;
    private final LoginUserProvider loginUserProvider;

    @PostMapping("/orders/create")
    public Result<MemberOrderCreateVO> createOrder(@Valid @RequestBody MemberOrderCreateDTO dto) {
        Long userId = loginUserProvider.getCurrentUserId();
        return Result.success(memberOrderService.createOrder(userId, dto));
    }

    @GetMapping("/orders/{orderNo}")
    public Result<MemberOrderDetailVO> getOrder(
            @PathVariable @NotBlank(message = "orderNo cannot be blank") String orderNo) {
        Long userId = loginUserProvider.getCurrentUserId();
        return Result.success(memberOrderService.getOrder(userId, orderNo));
    }

    @PutMapping("/orders/{orderNo}/cancel")
    public Result<Void> cancelOrder(
            @PathVariable @NotBlank(message = "orderNo cannot be blank") String orderNo) {
        Long userId = loginUserProvider.getCurrentUserId();
        memberOrderService.cancelOrder(userId, orderNo);
        return Result.success(null);
    }

    @PostMapping("/orders/{orderNo}/timeout")
    public Result<Void> reportOpenTimeout(
            @PathVariable @NotBlank(message = "orderNo cannot be blank") String orderNo,
            @RequestBody(required = false) Map<String, Object> body) {
        Long userId = loginUserProvider.getCurrentUserId();
        Object reasonValue = body == null ? null : body.get("reason");
        String reason = reasonValue == null ? null : String.valueOf(reasonValue);
        memberOrderService.reportOpenTimeout(userId, orderNo, reason);
        return Result.success(null);
    }

    @GetMapping("/orders/my")
    public Result<PageResponse<MemberOrderListItemVO>> myOrders(@Valid MemberMyOrderQueryDTO queryDTO) {
        Long userId = loginUserProvider.getCurrentUserId();
        return Result.success(memberOrderService.pageMyOrders(userId, queryDTO));
    }
}
