package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.service.pay.PayService;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pay")
@RequiredArgsConstructor
public class PayController {

    private final PayService payService;

    @PostMapping("/alipay/notify")
    public String alipayNotify(HttpServletRequest request) {
        Map<String, String> params = extractParams(request);
        payService.handleAlipayNotify(params);
        return "success";
    }

    @GetMapping("/order/detail")
    public CustomResponse<Map<String, Object>> orderDetail(@RequestParam("orderNo") String orderNo) {
        Map<String, Object> detail = payService.getOrderDetail(orderNo);
        return detail == null ? CustomResponse.error("订单不存在") : CustomResponse.success(detail);
    }

    private Map<String, String> extractParams(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            params.put(name, request.getParameter(name));
        }
        return params;
    }
}
