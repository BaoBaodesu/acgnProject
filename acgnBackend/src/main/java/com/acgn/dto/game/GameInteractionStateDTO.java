package com.acgn.dto.game;

import lombok.Data;

@Data
public class GameInteractionStateDTO {
    private boolean liked;
    private boolean disliked;
    private boolean inLibrary;
    private boolean inWishlist;
    private String userStatus;
}
