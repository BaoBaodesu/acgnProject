package com.acgn.dto.game;

import java.time.LocalDateTime;

import com.acgn.dto.IdNameVO;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class GamePatchModVO {

    private Long id;

    private String title;

    private String description;

    private String type;

    private String version;

    private String platform;

    private LocalDateTime updatedAt;

    private String downloadUrl;

    private IdNameVO associatedGame;
}
