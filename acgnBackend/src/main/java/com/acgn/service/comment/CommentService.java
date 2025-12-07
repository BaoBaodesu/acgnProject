package com.acgn.service.comment;

import com.acgn.dto.comment.CommentPageVO;
import com.acgn.dto.comment.CommentPostRequest;
import com.acgn.dto.comment.CommentVO;

public interface CommentService {

    CommentVO postComment(Long userId, CommentPostRequest req);

    CommentPageVO listComments(Integer targetType, Long targetId,
                               int page, int size, String order,
                               Long currentUserId);

    CommentPageVO listCommentTree(Integer targetType, Long targetId,
                                  int page, int size, String order, int replySize,
                                  Long currentUserId);

    CommentPageVO listReplies(Long parentCommentId,
                              int page, int size, String order,
                              Long currentUserId);

    CommentPageVO listUserComments(Long userId, int page, int size);

    void deleteComment(Long userId, Long commentId);

    void likeComment(Long userId, Long commentId);

    void cancelLikeComment(Long userId, Long commentId);

    void dislikeComment(Long userId, Long commentId);

    void cancelDislikeComment(Long userId, Long commentId);

    void reportComment(Long userId, Long commentId, String reason);
}
