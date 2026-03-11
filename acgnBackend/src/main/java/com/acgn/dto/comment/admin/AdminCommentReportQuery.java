package com.acgn.dto.comment.admin;

import lombok.Data;

@Data
public class AdminCommentReportQuery {

    private Integer page = 1;
    private Integer size = 10;
    private Integer status;
    private Long commentId;
    private Long reporterId;
    private Long commentUserId;
    private Integer targetType;
    private String keyword;
}
