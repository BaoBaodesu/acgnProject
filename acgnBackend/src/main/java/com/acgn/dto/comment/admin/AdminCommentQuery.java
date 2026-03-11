package com.acgn.dto.comment.admin;

import lombok.Data;

@Data
public class AdminCommentQuery {

    private Integer page = 1;
    private Integer size = 10;
    private Integer targetType;
    private Long targetId;
    private Long userId;
    private Integer status;
    private Integer pinned;
    private String keyword;
}
