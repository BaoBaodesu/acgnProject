package com.acgn.dto.portal;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AlbumPickerItem {

    private Long id;

    private String title;

    private String coverUrl;

    private LocalDateTime updateTime;
}
