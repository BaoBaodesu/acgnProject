package com.acgn.entity.game;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@TableName("game_patch_mod")
public class GamePatchMod {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long gameId;

    private String title;

    private String description;

    private String type;

    private String version;

    private String platformCode;

    private String downloadUrl;

    private LocalDateTime updatedAt;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    private Boolean enabled;
}
