package com.acgn.service.impl.game;

import com.acgn.common.ContentType;
import com.acgn.dto.game.news.GameNewsAdminSaveRequest;
import com.acgn.entity.Content;
import com.acgn.entity.GameNewsContent;
import com.acgn.entity.game.GameNews;
import com.acgn.mapper.ContentMapper;
import com.acgn.mapper.GameNewsContentMapper;
import com.acgn.mapper.GameNewsMapper;
import com.acgn.util.FileUploadUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameNewsAdminServiceImplTest {

    @Mock
    private ContentMapper contentMapper;
    @Mock
    private GameNewsMapper gameNewsMapper;
    @Mock
    private GameNewsContentMapper gameNewsContentMapper;
    @Mock
    private FileUploadUtil fileUploadUtil;

    @InjectMocks
    private GameNewsAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    void shouldDeleteHtmlRecordWhenUpdateClearsHtml() {
        Long id = 101L;
        Content content = new Content();
        content.setId(id);
        content.setContentType(ContentType.GAME_NEWS.getCode());
        content.setStatus(1);
        content.setIsDeleted(0);
        content.setCoverUrl("/cover-old.jpg");
        GameNews news = new GameNews();
        news.setId(id);
        news.setIsDeleted(0);
        news.setPublishTime(LocalDateTime.now());

        when(contentMapper.selectById(id)).thenReturn(content);
        when(gameNewsMapper.selectById(id)).thenReturn(news);
        when(gameNewsContentMapper.selectById(id)).thenReturn(new GameNewsContent());

        GameNewsAdminSaveRequest req = new GameNewsAdminSaveRequest();
        req.setId(id);
        req.setTitle("updated");
        req.setStatus(1);
        req.setContentText("plain text");
        req.setContentHtml("");
        req.setCoverUrl("/cover-old.jpg");

        service.update(req);

        verify(gameNewsContentMapper).deleteById(id);
        verify(gameNewsContentMapper, never()).updateById(any(GameNewsContent.class));
    }
}
