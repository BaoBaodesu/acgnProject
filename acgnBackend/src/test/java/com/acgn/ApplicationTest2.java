package com.acgn;

import com.acgn.common.ContentType;
import com.acgn.entity.Anime;
import com.acgn.entity.AnimeDetail;
import com.acgn.entity.Content;
import com.acgn.entity.ContentStats;
import com.acgn.entity.Video;
import com.acgn.service.anime.AnimeService;
import com.acgn.service.content.ContentService;
import com.acgn.service.content.ContentStatsService;
import com.acgn.service.video.VideoService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@SpringBootTest
@Transactional
public class ApplicationTest2 {

    @Autowired
    private AnimeService animeService;

    @Autowired
    private VideoService videoService;

    @Autowired
    private ContentService contentService;

    @Autowired
    private ContentStatsService contentStatsService;

    @Test
    void testAnimeLifecycle() {
        Anime anime = new Anime();
        anime.setTitleCn("测试番剧");
        anime.setTitleJp("テストアニメ");
        anime.setTitleEn("Test Anime");
        anime.setReleaseDate(LocalDate.of(2020, 1, 1));
        anime.setRegion("JP");
        anime.setTotalEpisodes(12);
        anime.setType("TV");
        anime.setStatus(1);

        AnimeDetail detail = new AnimeDetail();
        detail.setSummary("这是一个测试番剧");
        detail.setDirector("测试导演");
        detail.setProducer("测试制片人");
        detail.setStudio("测试工作室");
        detail.setMainCharacters("角色A, 角色B");
        detail.setMainCv("CV-A, CV-B");
        detail.setTags("冒险, 热血");

        Long animeId = animeService.createWithContent(anime, detail, "测试番剧", "http://example.com/cover1.png", 1);
        Assertions.assertNotNull(animeId, "番剧创建后应返回ID");

        Anime savedAnime = animeService.getById(animeId);
        Assertions.assertNotNull(savedAnime, "应能查询到新建的番剧");
        Assertions.assertEquals("测试番剧", savedAnime.getTitleCn(), "番剧中文标题应被保存");

        Content animeContent = contentService.getById(animeId);
        Assertions.assertNotNull(animeContent, "番剧对应的content应存在");
        Assertions.assertEquals(ContentType.ANIME.getCode(), animeContent.getContentType(), "content类型应为番剧");
        Assertions.assertEquals("测试番剧", animeContent.getTitle(), "content标题应与传入值一致");

        ContentStats animeStats = contentStatsService.lambdaQuery()
                .eq(ContentStats::getContentId, animeId)
                .eq(ContentStats::getContentType, ContentType.ANIME.getCode())
                .one();
        Assertions.assertNotNull(animeStats, "番剧统计数据应自动创建");
        Assertions.assertEquals(0L, animeStats.getViewCount(), "默认浏览量应为0");

        AnimeDetail savedDetail = animeService.getDetail(animeId);
        Assertions.assertNotNull(savedDetail, "应能查询到番剧详情");
        Assertions.assertEquals("这是一个测试番剧", savedDetail.getSummary(), "番剧简介应正确保存");

        Anime updatedAnime = new Anime();
        updatedAnime.setId(animeId);
        updatedAnime.setTitleCn("测试番剧第二季");
        updatedAnime.setTitleJp("テストアニメ2");
        updatedAnime.setTitleEn("Test Anime 2");
        updatedAnime.setReleaseDate(LocalDate.of(2021, 1, 1));
        updatedAnime.setRegion("CN");
        updatedAnime.setTotalEpisodes(24);
        updatedAnime.setType("OVA");
        updatedAnime.setStatus(2);

        AnimeDetail updatedDetail = new AnimeDetail();
        updatedDetail.setSummary("这是一个测试番剧的续作");
        updatedDetail.setDirector("新导演");
        updatedDetail.setProducer("新制片人");
        updatedDetail.setStudio("新工作室");
        updatedDetail.setMainCharacters("角色C, 角色D");
        updatedDetail.setMainCv("CV-C, CV-D");
        updatedDetail.setTags("奇幻, 冒险");

        boolean animeUpdated = animeService.updateWithDetail(updatedAnime, updatedDetail, "测试番剧第二季", "http://example.com/cover2.png", 2);
        Assertions.assertTrue(animeUpdated, "番剧更新应返回true");

        Content updatedAnimeContent = contentService.getById(animeId);
        Assertions.assertEquals("测试番剧第二季", updatedAnimeContent.getTitle(), "content标题应被更新");
        Assertions.assertEquals(2, updatedAnimeContent.getStatus(), "content状态应被更新");

        AnimeDetail refreshedDetail = animeService.getDetail(animeId);
        Assertions.assertEquals("这是一个测试番剧的续作", refreshedDetail.getSummary(), "番剧详情应被更新");

        boolean animeRemoved = animeService.removeAll(animeId);
        Assertions.assertTrue(animeRemoved, "番剧删除应返回true");
        Assertions.assertNull(animeService.getById(animeId), "番剧删除后不应能查询到记录");
        Assertions.assertNull(contentService.getById(animeId), "番剧删除后content应一并删除");
        long animeStatCount = contentStatsService.lambdaQuery()
                .eq(ContentStats::getContentId, animeId)
                .eq(ContentStats::getContentType, ContentType.ANIME.getCode())
                .count();
        Assertions.assertEquals(0L, animeStatCount, "番剧删除后统计记录应被清理");
    }

    @Test
    void testVideoLifecycle() {
        Video video = new Video();
        video.setSourceType(1);
        video.setSeriesType(1);
        video.setDurationSeconds(600);
        video.setResolution("1080P");
        video.setVideoUrl("http://example.com/video.mp4");
        video.setStatus(1);

        Long videoId = videoService.createWithContent(video, "测试视频", "http://example.com/video_cover.png", 1);
        Assertions.assertNotNull(videoId, "视频创建后应返回ID");

        Video savedVideo = videoService.getById(videoId);
        Assertions.assertNotNull(savedVideo, "应能查询到新建的视频记录");
        Assertions.assertEquals(1, savedVideo.getSourceType(), "视频来源类型应被保存");

        Content videoContent = contentService.getById(videoId);
        Assertions.assertNotNull(videoContent, "视频对应的content应存在");
        Assertions.assertEquals(ContentType.VIDEO.getCode(), videoContent.getContentType(), "content类型应为视频");
        Assertions.assertEquals("测试视频", videoContent.getTitle(), "content标题应与传入值一致");

        ContentStats videoStats = contentStatsService.lambdaQuery()
                .eq(ContentStats::getContentId, videoId)
                .eq(ContentStats::getContentType, ContentType.VIDEO.getCode())
                .one();
        Assertions.assertNotNull(videoStats, "视频统计数据应自动创建");
        Assertions.assertEquals(0L, videoStats.getLikeCount(), "默认点赞数量应为0");

        Video updatedVideo = new Video();
        updatedVideo.setId(videoId);
        updatedVideo.setSourceType(2);
        updatedVideo.setSeriesType(2);
        updatedVideo.setDurationSeconds(1200);
        updatedVideo.setResolution("4K");
        updatedVideo.setVideoUrl("http://example.com/video2.mp4");
        updatedVideo.setStatus(2);

        boolean videoUpdated = videoService.updateWithContent(updatedVideo, "测试视频第二版", "http://example.com/video_cover2.png", 2);
        Assertions.assertTrue(videoUpdated, "视频更新应返回true");

        Content updatedVideoContent = contentService.getById(videoId);
        Assertions.assertEquals("测试视频第二版", updatedVideoContent.getTitle(), "content标题应被更新");
        Assertions.assertEquals(2, updatedVideoContent.getStatus(), "content状态应被更新");

        boolean videoRemoved = videoService.removeAll(videoId);
        Assertions.assertTrue(videoRemoved, "视频删除应返回true");
        Assertions.assertNull(videoService.getById(videoId), "视频删除后不应能查询到记录");
        Assertions.assertNull(contentService.getById(videoId), "视频删除后content应一并删除");
        long videoStatCount = contentStatsService.lambdaQuery()
                .eq(ContentStats::getContentId, videoId)
                .eq(ContentStats::getContentType, ContentType.VIDEO.getCode())
                .count();
        Assertions.assertEquals(0L, videoStatCount, "视频删除后统计记录应被清理");
    }
}
