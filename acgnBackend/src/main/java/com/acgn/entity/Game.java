package com.acgn.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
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
@TableName("game")
public class Game {

    @TableId(type = IdType.INPUT)
    private Long id;

    @TableField(exist = false)
    private String title;

    @TableField(exist = false)
    private String subTitle;

    private String descrBrief;


    @TableField(exist = false)
    private String coverUrl;

    private String coverBannerUrl;

    private String officialUrl;

    private String description;

    @TableField(exist = false)
    private String platformCodes;

    @TableField(exist = false)
    private String heroImage;

    private LocalDate releaseDate;

    private String developer;

    private String publisher;

    @TableField(exist = false)
    private String region;

    @TableField(exist = false)
    private String supportLang;

    private Integer status;

    private Long downloadCount;

    @TableField(value = "upload_time", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER, fill = FieldFill.INSERT)
    private LocalDateTime uploadTime;

    @TableField(value = "update_time", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER, fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic(value = "0", delval = "1")
    @TableField("is_deleted")
    private Integer isDeleted;

    @TableField(exist = false)
    private List<String> supportLangList;

    @TableField(exist = false)
    private List<String> platformCodeList;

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

    public List<String> getPlatformCodeList() {
        if (platformCodeList != null) {
            return platformCodeList;
        }
        if (platformCodes == null || platformCodes.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.stream(platformCodes.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
}
