package com.acgn.vo.comment.admin;

import lombok.Data;

@Data
public class AdminCommentReportItemVO {

    private Long id;
    private Long commentId;
    private Long reporterId;
    private String reporterName;
    private String reason;
    private Integer status;
    private String createTime;
    private Long processedBy;
    private String processedByName;
    private String processedTime;
    private String processRemark;
    private Long commentUserId;
    private String commentUsername;
    private Integer commentStatus;
    private Integer targetType;
    private Long targetId;
    private String targetLabel;
    private String commentContent;
}
