package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("home_config_history")
public class HomeConfigHistory {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long configId;

    private Integer version;

    private Integer status;

    private String payloadJson;

    private Long operatorId;

    private String operation;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
