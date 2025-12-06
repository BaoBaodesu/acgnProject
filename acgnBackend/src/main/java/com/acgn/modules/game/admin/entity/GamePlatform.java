package com.acgn.modules.game.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("game_platform")
public class GamePlatform {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String vendor;
    private Integer sortOrder;
    private Boolean enabled;
}
