package com.acgn.controller;

import com.acgn.common.LoginUserProvider;
import com.acgn.common.Result;
import com.acgn.service.member.MemberService;
import com.acgn.vo.member.MemberMeVO;
import com.acgn.vo.member.VipPlanVO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/member")
public class MemberController {

    private final MemberService memberService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping("/me")
    public Result<MemberMeVO> me() {
        Long userId = loginUserProvider.getCurrentUserIdOrNull();
        if (userId == null) {
            return Result.error(401, "用户未登录");
        }
        return Result.success(memberService.getMemberMe(userId));
    }

    @GetMapping("/plans")
    public Result<List<VipPlanVO>> plans() {
        return Result.success(memberService.listActivePlans());
    }
}

