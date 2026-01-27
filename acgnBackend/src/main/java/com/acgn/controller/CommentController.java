package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.comment.CommentPageVO;
import com.acgn.dto.comment.CommentPostRequest;
import com.acgn.dto.comment.CommentVO;
import com.acgn.service.comment.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;
    private final LoginUserProvider loginUserProvider;

    @PostMapping
    public CustomResponse<CommentVO> post(@RequestBody CommentPostRequest req) {
        Long uid = loginUserProvider.getCurrentUserId();
        CommentVO vo = commentService.postComment(uid, req);
        return CustomResponse.success(vo);
    }

    @GetMapping
    public CustomResponse<CommentPageVO> list(@RequestParam Integer targetType,
                                              @RequestParam Long targetId,
                                              @RequestParam(defaultValue = "1") Integer page,
                                              @RequestParam(defaultValue = "20") Integer size,
                                              @RequestParam(defaultValue = "hot") String order) {
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        CommentPageVO vo = commentService.listComments(targetType, targetId, page, size, order, uid);
        return CustomResponse.success(vo);
    }

    @GetMapping("/tree")
    public CustomResponse<CommentPageVO> tree(@RequestParam Integer targetType,
                                              @RequestParam Long targetId,
                                              @RequestParam(defaultValue = "1") Integer page,
                                              @RequestParam(defaultValue = "20") Integer size,
                                              @RequestParam(defaultValue = "hot") String order,
                                              @RequestParam(defaultValue = "3") Integer replySize) {
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        CommentPageVO vo = commentService.listCommentTree(targetType, targetId, page, size, order, replySize, uid);
        return CustomResponse.success(vo);
    }

    @GetMapping("/{id:\\d+}/replies")
    public CustomResponse<CommentPageVO> replies(@PathVariable("id") Long commentId,
                                                 @RequestParam(defaultValue = "1") Integer page,
                                                 @RequestParam(defaultValue = "20") Integer size,
                                                 @RequestParam(defaultValue = "new") String order) {
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        CommentPageVO vo = commentService.listReplies(commentId, page, size, order, uid);
        return CustomResponse.success(vo);
    }

    @DeleteMapping("/{id:\\d+}")
    public CustomResponse<Void> delete(@PathVariable("id") Long id) {
        Long uid = loginUserProvider.getCurrentUserId();
        commentService.deleteComment(uid, id);
        return CustomResponse.success();
    }

    @PostMapping("/{id:\\d+}/like")
    public CustomResponse<Void> like(@PathVariable("id") Long id) {
        Long uid = loginUserProvider.getCurrentUserId();
        commentService.likeComment(uid, id);
        return CustomResponse.success();
    }

    @DeleteMapping("/{id:\\d+}/like")
    public CustomResponse<Void> cancelLike(@PathVariable("id") Long id) {
        Long uid = loginUserProvider.getCurrentUserId();
        commentService.cancelLikeComment(uid, id);
        return CustomResponse.success();
    }

    @PostMapping("/{id:\\d+}/dislike")
    public CustomResponse<Void> dislike(@PathVariable("id") Long id) {
        Long uid = loginUserProvider.getCurrentUserId();
        commentService.dislikeComment(uid, id);
        return CustomResponse.success();
    }

    @DeleteMapping("/{id:\\d+}/dislike")
    public CustomResponse<Void> cancelDislike(@PathVariable("id") Long id) {
        Long uid = loginUserProvider.getCurrentUserId();
        commentService.cancelDislikeComment(uid, id);
        return CustomResponse.success();
    }

    @PostMapping("/{id:\\d+}/report")
    public CustomResponse<Void> report(@PathVariable("id") Long id, @RequestBody Map<String, String> body) {
        Long uid = loginUserProvider.getCurrentUserId();
        commentService.reportComment(uid, id, body.get("reason"));
        return CustomResponse.success();
    }
}
