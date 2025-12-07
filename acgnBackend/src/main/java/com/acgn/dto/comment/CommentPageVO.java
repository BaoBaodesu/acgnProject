package com.acgn.dto.comment;

import lombok.Data;

import java.util.List;

@Data
public class CommentPageVO {
    private long total;
    private int page;
    private int size;
    private List<CommentVO> list;
}
