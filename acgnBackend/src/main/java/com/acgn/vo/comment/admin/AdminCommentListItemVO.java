package com.acgn.vo.comment.admin;

import lombok.Data;

@Data
public class AdminCommentListItemVO {

    private Long id;
    private Integer targetType;
    private Long targetId;
    private String targetLabel;
    private Long userId;
    private String username;
    private String avatar;
    private String content;
    private Long likeCount;
    private Long unlikeCount;
    private Boolean pinned;
    private Integer status;
    private Long parentId;
    private String parentContent;
    private Integer replyCount;
    private Integer reportCount;
    private String createTime;
    private String updateTime;
}
