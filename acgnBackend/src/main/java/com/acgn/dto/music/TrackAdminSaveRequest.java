package com.acgn.dto.music;

import com.acgn.util.IdParseUtils;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
public class TrackAdminSaveRequest {
    private Long contentId;
    private String title;
    private String coverUrl;
    private Long albumId;
    private String albumName;
    /** 前端可能传字符串数组避免精度丢失，反序列化后存于此，getArtistIds 返回 List&lt;Long&gt; */
    private List<String> artistIds;
    private String artistName;
    private Integer durationSeconds;
    private Integer status;
    /** 同上，getTagIds 返回 List&lt;Long&gt; */
    private List<String> tagIds;

    public List<Long> getArtistIdsAsLong() {
        return artistIds == null ? Collections.emptyList() : IdParseUtils.toLongList(artistIds);
    }

    public List<Long> getTagIdsAsLong() {
        return tagIds == null ? Collections.emptyList() : IdParseUtils.toLongList(tagIds);
    }
}
