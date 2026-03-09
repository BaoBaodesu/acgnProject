package com.acgn.controller;

import com.acgn.common.LoginUserProvider;
import com.acgn.common.Result;
import com.acgn.dto.member.MemberPointsLogQueryDTO;
import com.acgn.service.member.MemberPointsService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.member.MemberPointsLogItemVO;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/member/points")
public class MemberPointsController {

    private final LoginUserProvider loginUserProvider;
    private final MemberPointsService memberPointsService;

    @GetMapping("/logs")
    public Result<PageResponse<MemberPointsLogItemVO>> logs(@Valid MemberPointsLogQueryDTO queryDTO) {
        Long userId = loginUserProvider.getCurrentUserId();
        return Result.success(memberPointsService.pageMyPointsLogs(userId, queryDTO));
    }
}
