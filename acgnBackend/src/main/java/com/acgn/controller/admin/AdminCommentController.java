package com.acgn.controller.admin;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.comment.admin.AdminCommentPinRequest;
import com.acgn.dto.comment.admin.AdminCommentQuery;
import com.acgn.dto.comment.admin.AdminCommentReportProcessRequest;
import com.acgn.dto.comment.admin.AdminCommentReportQuery;
import com.acgn.dto.comment.admin.AdminCommentStatusUpdateRequest;
import com.acgn.service.comment.AdminCommentModerationService;
import com.acgn.vo.comment.admin.AdminCommentDetailVO;
import com.acgn.vo.comment.admin.AdminCommentListItemVO;
import com.acgn.vo.comment.admin.AdminCommentReportDetailVO;
import com.acgn.vo.comment.admin.AdminCommentReportItemVO;
import com.acgn.vo.common.PageResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/comments")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
public class AdminCommentController {

    private final AdminCommentModerationService adminCommentModerationService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping
    public CustomResponse<PageResponse<AdminCommentListItemVO>> pageComments(AdminCommentQuery query) {
        return CustomResponse.success(adminCommentModerationService.pageComments(query));
    }

    @GetMapping("/{id:\\d+}")
    public CustomResponse<AdminCommentDetailVO> detail(@PathVariable("id") Long id) {
        return CustomResponse.success(adminCommentModerationService.getCommentDetail(id));
    }

    @PutMapping("/{id:\\d+}/status")
    public CustomResponse<Void> updateStatus(@PathVariable("id") Long id,
                                             @RequestBody AdminCommentStatusUpdateRequest request) {
        adminCommentModerationService.updateCommentStatus(loginUserProvider.getCurrentUserId(), id, request);
        return CustomResponse.success();
    }

    @PutMapping("/{id:\\d+}/pin")
    public CustomResponse<Void> updatePin(@PathVariable("id") Long id,
                                          @RequestBody AdminCommentPinRequest request) {
        adminCommentModerationService.updateCommentPin(id, request);
        return CustomResponse.success();
    }

    @GetMapping("/{id:\\d+}/reports")
    public CustomResponse<List<AdminCommentReportItemVO>> listCommentReports(@PathVariable("id") Long id) {
        return CustomResponse.success(adminCommentModerationService.listCommentReports(id));
    }

    @GetMapping("/reports")
    public CustomResponse<PageResponse<AdminCommentReportItemVO>> pageReports(AdminCommentReportQuery query) {
        return CustomResponse.success(adminCommentModerationService.pageReports(query));
    }

    @GetMapping("/reports/{id:\\d+}")
    public CustomResponse<AdminCommentReportDetailVO> reportDetail(@PathVariable("id") Long id) {
        return CustomResponse.success(adminCommentModerationService.getReportDetail(id));
    }

    @PutMapping("/reports/{id:\\d+}/resolve")
    public CustomResponse<Void> resolveReport(@PathVariable("id") Long id,
                                              @RequestBody(required = false) AdminCommentReportProcessRequest request) {
        adminCommentModerationService.resolveReport(loginUserProvider.getCurrentUserId(), id, request);
        return CustomResponse.success();
    }

    @PutMapping("/reports/{id:\\d+}/reject")
    public CustomResponse<Void> rejectReport(@PathVariable("id") Long id,
                                             @RequestBody(required = false) AdminCommentReportProcessRequest request) {
        adminCommentModerationService.rejectReport(loginUserProvider.getCurrentUserId(), id, request);
        return CustomResponse.success();
    }
}
