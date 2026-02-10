package com.acgn.service.novel.dto;

import lombok.Data;
import org.springframework.util.StringUtils;

@Data
public class NovelImportOptions {

    private Long novelId;

    /** EPUB 导入目标卷ID，未指定时默认 1 */
    private Long volumeId;

    private ImportMode importMode = ImportMode.APPEND;

    private SplitStrategy splitStrategy = SplitStrategy.AUTO;

    /** 自定义章节正则，仅在 REGEX 模式下生效 */
    private String chapterPattern;

    /** 当 append 时是否继承已有章节索引，否则从 1 开始 */
    private boolean continueIndex = true;

    /** 文件编码，默认 UTF-8 */
    private String encoding = "UTF-8";

    /** 起始章节序号 */
    private Integer startIndex = 1;

    /** 是否将导入章节设置为 VIP */
    private Boolean isVip;

    public String resolvedPattern() {
        if (splitStrategy == SplitStrategy.REGEX && StringUtils.hasText(chapterPattern)) {
            return chapterPattern;
        }
        return "^\\s*第[\\s\\S]{0,20}章\\s*[\\S]*$";
    }

    public enum SplitStrategy {
        AUTO,
        REGEX
    }

    public enum ImportMode {
        APPEND,
        REPLACE_SAME_INDEX,
        CLEAR_AND_IMPORT
    }
}
