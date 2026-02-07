package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("home_section_config")
public class HomeSectionConfig {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long configId;

    private String sectionKey;

    private Integer enabled;

    private Integer sortOrder;

    private Integer maxItems;

    private Integer refreshInterval;

    private String extraConfig;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
