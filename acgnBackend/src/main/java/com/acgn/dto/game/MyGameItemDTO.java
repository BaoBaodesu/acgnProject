package com.acgn.dto.game;

import lombok.Data;

import java.util.Date;

@Data
public class MyGameItemDTO {
    private long contentId;
    private long gameId;
    private String title;
    private String coverUrl;
    private String platformText;
    private Date releaseDate;
    private boolean inLibrary;
    private boolean inWishlist;
}
