package com.acgn.entity.game;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@TableName("game_base")
public class Game {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String subTitle;

    private String descrBrief;

    private String description;

    private String coverUrl;

    private String heroImage;

    private LocalDate releaseDate;

    private String developer;

    private String publisher;

    private String region;

    private String supportLang;

    private String status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private List<String> supportLangList;

    public List<String> getSupportLangList() {
        if (supportLangList != null) {
            return supportLangList;
        }
        if (supportLang == null || supportLang.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.stream(supportLang.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
}
