package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("novel_volume")
public class NovelVolume {

    @TableId
    private Long id;

    @TableField("novel_id")
    private Long novelId;

    private String title;

    @TableField("volume_index")
    private Integer volumeIndex;

    @TableField("content_root")
    private String contentRoot;

    @TableField("cover_rel_path")
    private String coverRelPath;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic(value = "0", delval = "1")
    @TableField(value = "is_deleted", insertStrategy = FieldStrategy.NOT_NULL)
    private Integer isDeleted;
}
