package com.acgn.vo.comment.admin;

import java.util.List;
import lombok.Data;

@Data
public class AdminCommentDetailVO {

    private AdminCommentListItemVO comment;
    private List<AdminCommentReportItemVO> reports;
}
