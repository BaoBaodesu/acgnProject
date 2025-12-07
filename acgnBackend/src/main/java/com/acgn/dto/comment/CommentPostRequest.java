package com.acgn.dto.comment;

import lombok.Data;

@Data
public class CommentPostRequest {
    private Integer targetType;
    private Long targetId;
    private Long parentId;
    private String content;
    private Long quoteCommentId;
}
