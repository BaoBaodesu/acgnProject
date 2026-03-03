package com.acgn.dto.game.news;

import lombok.Data;

@Data
public class GameNewsImportResult {

    /**
     * 纯文本内容，用于摘要或回退展示。
     */
    private String contentText;

    /**
     * 富文本 HTML 内容，用于详情页渲染。
     */
    private String contentHtml;
}

