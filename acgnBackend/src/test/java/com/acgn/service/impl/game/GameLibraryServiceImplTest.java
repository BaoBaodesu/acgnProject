package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.MyGameItemVO;
import com.acgn.dto.MyGameQuery;
import com.acgn.dto.PageResult;
import com.acgn.entity.Content;
import com.acgn.entity.FavoriteItem;
import com.acgn.entity.Game;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.FavoriteItemMapper;
import com.acgn.mapper.GameMapper;
import com.acgn.mapper.UserActionMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

class GameLibraryServiceImplTest {

    @Mock
    private FavoriteItemMapper favoriteItemMapper;
    @Mock
    private UserActionMapper userActionMapper;
    @Mock
    private ContentMapper contentMapper;
    @Mock
    private GameMapper gameMapper;
    @Mock
    private GamePlatformPersistenceSupport gamePlatformPersistenceSupport;

    @InjectMocks
    private GameLibraryServiceImpl service = new GameLibraryServiceImpl(
            favoriteItemMapper,
            userActionMapper,
            contentMapper,
            gameMapper,
            new ObjectMapper(),
            gamePlatformPersistenceSupport
    );

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
        service = new GameLibraryServiceImpl(
                favoriteItemMapper,
                userActionMapper,
                contentMapper,
                gameMapper,
                new ObjectMapper(),
                gamePlatformPersistenceSupport
        );
    }

    @Test
    void shouldUseFavoriteCreatedAtAsAddedDate() {
        long userId = 9L;
        long gameId = 21L;
        LocalDateTime favoriteTime = LocalDateTime.of(2026, 3, 1, 10, 0);
        LocalDateTime progressTime = LocalDateTime.of(2026, 3, 2, 15, 30);

        FavoriteItem favoriteItem = new FavoriteItem();
        favoriteItem.setTargetId(gameId);
        favoriteItem.setCreatedAt(favoriteTime);
        when(favoriteItemMapper.selectList(any())).thenReturn(Collections.singletonList(favoriteItem));

        Content content = new Content();
        content.setId(gameId);
        content.setTitle("Game");
        content.setContentType(ContentType.GAME.getCode());
        content.setIsDeleted(0);
        content.setCoverUrl("/cover.jpg");
        when(contentMapper.selectBatchIds(any())).thenReturn(Collections.singletonList(content));

        Game game = new Game();
        game.setId(gameId);
        game.setReleaseDate(LocalDate.of(2026, 3, 3));
        game.setIsDeleted(0);
        when(gameMapper.selectBatchIds(any())).thenReturn(Collections.singletonList(game));
        when(gamePlatformPersistenceSupport.populatePlatformCodes(anyList())).thenAnswer(invocation -> {
            List<Game> games = invocation.getArgument(0);
            return games;
        });

        UserAction progress = new UserAction();
        progress.setContentId(gameId);
        progress.setAction(UserActionType.PROGRESS.getCode());
        progress.setCreatedAt(progressTime);
        progress.setExtra("{\"gameStatus\":\"playing\"}");
        when(userActionMapper.selectList(any())).thenReturn(Collections.singletonList(progress));

        PageResult<MyGameItemVO> result = service.pageMyGames(userId, new MyGameQuery());

        assertEquals(1L, result.getTotal());
        MyGameItemVO item = result.getItems().get(0);
        assertNotNull(item);
        assertEquals(favoriteTime, item.getAddedDate());
        assertEquals(progressTime, item.getLastPlayed());
    }
}
