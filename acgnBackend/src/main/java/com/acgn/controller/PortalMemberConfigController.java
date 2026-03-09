package com.acgn.controller;

import com.acgn.common.Result;
import com.acgn.service.member.MemberService;
import com.acgn.vo.member.MemberPortalConfigVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/portal/config")
public class PortalMemberConfigController {

    private final MemberService memberService;

    @GetMapping("/member")
    public Result<MemberPortalConfigVO> memberConfig() {
        MemberPortalConfigVO vo = new MemberPortalConfigVO();
        vo.setMemberPrivilegeConfig(memberService.getMemberPrivilegeConfig());
        vo.setPaymentChannelConfig(memberService.getPaymentChannelConfig());
        return Result.success(vo);
    }
}
