package com.acgn.service.comment;

import com.acgn.dto.comment.admin.AdminCommentPinRequest;
import com.acgn.dto.comment.admin.AdminCommentQuery;
import com.acgn.dto.comment.admin.AdminCommentReportProcessRequest;
import com.acgn.dto.comment.admin.AdminCommentReportQuery;
import com.acgn.dto.comment.admin.AdminCommentStatusUpdateRequest;
import com.acgn.vo.comment.admin.AdminCommentDetailVO;
import com.acgn.vo.comment.admin.AdminCommentReportDetailVO;
import com.acgn.vo.comment.admin.AdminCommentReportItemVO;
import com.acgn.vo.comment.admin.AdminCommentListItemVO;
import com.acgn.vo.common.PageResponse;
import java.util.List;

public interface AdminCommentModerationService {

    PageResponse<AdminCommentListItemVO> pageComments(AdminCommentQuery query);

    AdminCommentDetailVO getCommentDetail(Long commentId);

    void updateCommentStatus(Long operatorId, Long commentId, AdminCommentStatusUpdateRequest request);

    void updateCommentPin(Long commentId, AdminCommentPinRequest request);

    PageResponse<AdminCommentReportItemVO> pageReports(AdminCommentReportQuery query);

    AdminCommentReportDetailVO getReportDetail(Long reportId);

    List<AdminCommentReportItemVO> listCommentReports(Long commentId);

    void resolveReport(Long operatorId, Long reportId, AdminCommentReportProcessRequest request);

    void rejectReport(Long operatorId, Long reportId, AdminCommentReportProcessRequest request);
}
