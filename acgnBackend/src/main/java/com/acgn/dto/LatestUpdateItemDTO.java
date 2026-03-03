package com.acgn.dto;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 最近更新条目 DTO，用于首页与 /portal/latest 接口。
 */
@Data
public class LatestUpdateItemDTO {

    private Long contentId;
    private Integer contentType;
    private String title;
    private String coverUrl;
    /** 更新进度文案：第 X 集 / 第 X 话 / 第 X 章 */
    private String updateLabel;
    private LocalDateTime updateTime;
    /** 番剧/视频：最新集 ID，用于跳转播放 */
    private Long episodeId;
    /** 漫画/小说：最新章 ID，用于跳转阅读 */
    private Long chapterId;
}
