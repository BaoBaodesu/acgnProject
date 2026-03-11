package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("comment_report")
public class CommentReport {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("comment_id")
    private Long commentId;

    @TableField("reporter_id")
    private Long reporterId;

    private String reason;

    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField("processed_by")
    private Long processedBy;

    @TableField("processed_time")
    private LocalDateTime processedTime;

    @TableField("process_remark")
    private String processRemark;
}
