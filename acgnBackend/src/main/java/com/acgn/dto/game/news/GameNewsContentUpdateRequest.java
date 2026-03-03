package com.acgn.dto.game.news;

import lombok.Data;

@Data
public class GameNewsContentUpdateRequest {

    private String contentText;
    private String contentHtml;
}
