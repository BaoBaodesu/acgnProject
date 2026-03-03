package com.acgn.dto.comment;

import lombok.Data;

@Data
public class CommentPostRequest {
    private Integer targetType;
    private Long targetId;
    private Long parentId;
    private String content;
    private Long quoteCommentId;

    /** 兼容前端传字符串或数字，避免大 ID 精度丢失 */
    public void setTargetId(Object targetId) {
        this.targetId = parseLong(targetId);
    }

    /** 兼容前端传字符串或数字 */
    public void setParentId(Object parentId) {
        this.parentId = parseLong(parentId);
    }

    private static Long parseLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).longValue();
        String s = o.toString().trim();
        if (s.isEmpty()) return null;
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
