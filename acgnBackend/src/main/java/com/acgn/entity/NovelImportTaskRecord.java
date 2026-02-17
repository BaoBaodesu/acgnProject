package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("novel_import_task")
public class NovelImportTaskRecord {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("task_id")
    private String taskId;

    @TableField("novel_id")
    private Long novelId;

    private String status;

    private Integer progress;

    private String error;

    @TableField("result_json")
    private String resultJson;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
