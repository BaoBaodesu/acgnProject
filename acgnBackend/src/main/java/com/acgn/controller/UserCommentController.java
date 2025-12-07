package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.comment.CommentPageVO;
import com.acgn.service.comment.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user/comments")
@RequiredArgsConstructor
public class UserCommentController {

    private final CommentService commentService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping
    public CustomResponse<CommentPageVO> list(@RequestParam(defaultValue = "1") Integer page,
                                              @RequestParam(defaultValue = "20") Integer size) {
        Long uid = loginUserProvider.getCurrentUserId();
        CommentPageVO vo = commentService.listUserComments(uid, page, size);
        return CustomResponse.success(vo);
    }
}
