package com.acgn.dto.novel;

import java.util.Date;
import lombok.Data;

@Data
public class MyFavoriteNovelDTO {
    private long contentId;
    private String title;
    private String coverUrl;
    private Long chapterId;
    private Integer chapterIndex;
    private String chapterTitle;
    private Date favoriteTime;
}
