package com.acgn.dto.comment;

import lombok.Data;

import java.util.List;

@Data
public class CommentVO {
    private Long id;
    private Long userId;
    private String username;
    private String avatar;
    private String content;
    private Long likeCount;
    private Long unlikeCount;
    private Boolean pinned;
    private Integer status;
    private String timeText;
    private Integer replyCount;
    private Boolean likedByCurrentUser;
    private Boolean dislikedByCurrentUser;
    private Boolean reportedByCurrentUser;
    private List<CommentVO> replies;
    private Integer replyTotal;
    /** 父评论ID，回复时非空 */
    private Long parentId;
    /** 被回复用户ID，回复时由父评论作者填充 */
    private Long replyToUserId;
    /** 被回复用户昵称，用于展示「回复 @xxx」 */
    private String replyToUsername;
}
