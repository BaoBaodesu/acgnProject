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
    private List<CommentVO> replies;
    private Integer replyTotal;
}
