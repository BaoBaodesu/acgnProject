package com.acgn.dto.search;

import java.util.List;
import lombok.Data;

@Data
public class SearchResultVO {

    private String q;

    private ContentCardVO topResult;

    private List<ContentCardVO> animeList;

    private List<ContentCardVO> comicList;

    private List<ContentCardVO> novelList;

    private List<ContentCardVO> gameList;

    private List<ContentCardVO> musicList;

    private List<UserCardVO> userList;
}
