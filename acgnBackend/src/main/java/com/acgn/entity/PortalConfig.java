package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("portal_config")
public class PortalConfig {

    @TableId(value = "config_key", type = IdType.INPUT)
    private String configKey;

    @TableField("config_value")
    private String configValue;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
