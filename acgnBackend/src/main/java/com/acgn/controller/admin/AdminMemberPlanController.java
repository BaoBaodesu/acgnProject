package com.acgn.controller.admin;

import com.acgn.common.Result;
import com.acgn.dto.member.VipPlanSaveDTO;
import com.acgn.dto.member.VipPlanStatusUpdateDTO;
import com.acgn.service.member.MemberService;
import com.acgn.vo.member.VipPlanVO;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/admin/member/plans")
@PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
public class AdminMemberPlanController {

    private final MemberService memberService;

    @GetMapping
    public Result<List<VipPlanVO>> list() {
        return Result.success(memberService.listAllPlans());
    }

    @PostMapping
    public Result<Long> create(@Valid @RequestBody VipPlanSaveDTO dto) {
        return Result.success(memberService.createPlan(dto));
    }

    @PutMapping("/{id}")
    public Result<Void> update(
            @PathVariable @Min(value = 1, message = "套餐ID不合法") Long id,
            @Valid @RequestBody VipPlanSaveDTO dto) {
        memberService.updatePlan(id, dto);
        return Result.success("OK");
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(
            @PathVariable @Min(value = 1, message = "套餐ID不合法") Long id,
            @Valid @RequestBody VipPlanStatusUpdateDTO dto) {
        memberService.updatePlanStatus(id, dto.getStatus());
        return Result.success("OK");
    }
}

