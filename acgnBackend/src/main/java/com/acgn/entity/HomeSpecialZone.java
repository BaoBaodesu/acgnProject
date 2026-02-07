package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("home_special_zone")
public class HomeSpecialZone {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long configId;

    private Integer zoneType;

    private String title;

    private String subtitle;

    private String coverImageUrl;

    private String backgroundColor;

    private Integer linkType;

    private String linkTarget;

    private Integer countdownEnabled;

    private LocalDateTime countdownTargetTime;

    private String countdownText;

    private String position;

    private Integer sortOrder;

    private Integer enabled;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
