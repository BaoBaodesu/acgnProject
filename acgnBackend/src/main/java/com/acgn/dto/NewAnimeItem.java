package com.acgn.dto;

import lombok.Data;

/**
 * 单个新番条目配置
 */
@Data
public class NewAnimeItem {

    /** 关联的番剧 ID */
    private Long id;

    /** 兼容 animeId 字段，部分前端会读取 animeId */
    private Long animeId;

    /** 展示标题 */
    private String title;

    /** 展示封面（相对路径或绝对地址） */
    private String cover;

    /** 兼容 coverUrl 字段，方便前端直接使用 */
    private String coverUrl;

    /** 简介 */
    private String desc;

    /** 类型：new / continue */
    private String type;

    /** 角标文本，例如 新作、续作 */
    private String tag;

    /** 角标样式类名 */
    private String tagClass;
}
