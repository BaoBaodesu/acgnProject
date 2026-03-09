package com.acgn.controller;

import com.acgn.common.Result;
import com.acgn.config.AlipayProperties;
import com.acgn.service.member.MemberPayCallbackService;
import com.acgn.vo.member.MemberPayReturnVO;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.Map;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/member/pay")
public class MemberPayController {

    private final MemberPayCallbackService memberPayCallbackService;
    private final AlipayProperties alipayProperties;

    @GetMapping("/return")
    public Object payReturn(
            @RequestParam Map<String, String> params,
            HttpServletResponse response) throws IOException {
        MemberPayReturnVO vo = memberPayCallbackService.parseReturnParams(params);
        String resultPageUrl = alipayProperties.getResultPageUrl();
        if (StringUtils.hasText(resultPageUrl)) {
            response.sendRedirect(appendOrderNo(resultPageUrl, vo.getOrderNo()));
            return null;
        }
        return Result.success(vo);
    }

    @PostMapping("/notify/alipay")
    public String alipayNotify(@RequestParam Map<String, String> params) {
        String result = memberPayCallbackService.handleAlipayNotify(params);
        if (!"success".equals(result)) {
            log.warn("alipay notify failed, orderNo={}", params.get("out_trade_no"));
        }
        return result;
    }

    private String appendOrderNo(String url, String orderNo) throws IOException {
        String separator = url.contains("?") ? "&" : "?";
        String encodedOrderNo = URLEncoder.encode(orderNo == null ? "" : orderNo, "UTF-8");
        return url + separator + "orderNo=" + encodedOrderNo;
    }
}

