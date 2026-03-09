package com.acgn.service.impl.portal;

import com.acgn.common.ContentType;
import com.acgn.common.Result;
import com.acgn.dto.CarouselItemDTO;
import com.acgn.dto.PageResult;
import com.acgn.entity.Album;
import com.acgn.entity.ComicChapter;
import com.acgn.entity.Content;
import com.acgn.entity.HomeCarouselItem;
import com.acgn.entity.Music;
import com.acgn.entity.NovelChapter;
import com.acgn.entity.VideoEpisode;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.ComicChapterMapper;
import com.acgn.mapper.HomeCarouselItemMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.mapper.NovelChapterMapper;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.portal.HomeCarouselService;
import com.acgn.util.FileUploadUtil;
import com.acgn.vo.CarouselItemVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class HomeCarouselServiceImpl implements HomeCarouselService {

    private final HomeCarouselItemMapper carouselItemMapper;
    private final FileUploadUtil fileUploadUtil;
    private final ContentService contentService;
    private final MusicMapper musicMapper;
    private final AlbumMapper albumMapper;
    private final VideoEpisodeMapper videoEpisodeMapper;
    private final ComicChapterMapper comicChapterMapper;
    private final NovelChapterMapper novelChapterMapper;
    private static final int IMAGE_TYPE_CONTENT = 1;
    private static final int IMAGE_TYPE_UPLOAD = 2;

    @Override
    public List<CarouselItemVO> getCarouselList(Long configId) {
        List<HomeCarouselItem> items = carouselItemMapper.selectList(
                Wrappers.<HomeCarouselItem>lambdaQuery()
                        .eq(HomeCarouselItem::getConfigId, configId)
                        .orderByAsc(HomeCarouselItem::getSortOrder)
        );
        return toVoList(items);
    }

    @Override
    public PageResult<CarouselItemVO> getCarouselPage(Long configId, Integer page, Integer pageSize) {
        int p = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        normalizeSortOrders(configId);
        Page<HomeCarouselItem> mpPage = carouselItemMapper.selectPage(
                new Page<>(p, size),
                Wrappers.<HomeCarouselItem>lambdaQuery()
                        .eq(HomeCarouselItem::getConfigId, configId)
                        .orderByAsc(HomeCarouselItem::getSortOrder)
        );
        List<CarouselItemVO> items = toVoList(mpPage.getRecords());
        return new PageResult<CarouselItemVO>()
                .setTotal(mpPage.getTotal())
                .setPage((int) mpPage.getCurrent())
                .setPageSize((int) mpPage.getSize())
                .setItems(items);
    }

    @Override
    public void moveCarouselItem(Long id, String direction) {
        HomeCarouselItem item = carouselItemMapper.selectById(id);
        if (item == null) {
            throw new RuntimeException("轮播图不存在");
        }
        Long configId = item.getConfigId();
        Integer currentOrder = item.getSortOrder();
        if (currentOrder == null) {
            currentOrder = 1;
        }
        LambdaQueryWrapper<HomeCarouselItem> wrapper = Wrappers.<HomeCarouselItem>lambdaQuery()
                .eq(HomeCarouselItem::getConfigId, configId);
        if ("up".equalsIgnoreCase(direction) && currentOrder > 1) {
            HomeCarouselItem prev = carouselItemMapper.selectOne(
                    wrapper.eq(HomeCarouselItem::getSortOrder, currentOrder - 1));
            if (prev != null) {
                item.setSortOrder(currentOrder - 1);
                prev.setSortOrder(currentOrder);
                carouselItemMapper.updateById(item);
                carouselItemMapper.updateById(prev);
            }
        } else if ("down".equalsIgnoreCase(direction)) {
            HomeCarouselItem next = carouselItemMapper.selectOne(
                    wrapper.eq(HomeCarouselItem::getSortOrder, currentOrder + 1));
            if (next != null) {
                item.setSortOrder(currentOrder + 1);
                next.setSortOrder(currentOrder);
                carouselItemMapper.updateById(item);
                carouselItemMapper.updateById(next);
            }
        }
    }

    @Override
    public CarouselItemVO addCarouselItem(CarouselItemDTO dto) {
        HomeCarouselItem item = new HomeCarouselItem();
        applyDto(item, dto);
        normalizeSubContentSelection(item);
        validateSelectionUnique(item, null);
        Integer maxSort = carouselItemMapper.selectMaxSortOrder(dto.getConfigId());
        item.setSortOrder(maxSort == null ? 1 : maxSort + 1);
        if (item.getEnabled() == null) {
            item.setEnabled(1);
        }
        item.setClickCount(0);
        item.setExposureCount(0);
        carouselItemMapper.insert(item);
        return toVo(item, findContent(item.getContentId()));
    }

    @Override
    public CarouselItemVO updateCarouselItem(CarouselItemDTO dto) {
        HomeCarouselItem item = carouselItemMapper.selectById(dto.getId());
        if (item == null) {
            throw new RuntimeException("轮播图不存在");
        }
        String oldCustomImageUrl = item.getCustomImageUrl();
        Integer oldImageType = item.getImageType();
        applyDto(item, dto);
        normalizeSubContentSelection(item);
        validateSelectionUnique(item, item.getId());
        carouselItemMapper.updateById(item);
        cleanupCustomImage(oldCustomImageUrl, item.getCustomImageUrl(), oldImageType, item.getImageType());
        return toVo(item, findContent(item.getContentId()));
    }

    @Override
    public void deleteCarouselItem(Long id) {
        HomeCarouselItem item = carouselItemMapper.selectById(id);
        Long configId = item == null ? null : item.getConfigId();
        carouselItemMapper.deleteById(id);
        if (item != null) {
            cleanupCustomImageOnDelete(item.getCustomImageUrl(), item.getImageType());
        }
        normalizeSortOrders(configId);
    }

    @Override
    public void sortCarouselItems(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        int sortOrder = 1;
        for (Long id : ids) {
            HomeCarouselItem item = carouselItemMapper.selectById(id);
            if (item != null) {
                item.setSortOrder(sortOrder++);
                carouselItemMapper.updateById(item);
            }
        }
    }

    @Override
    public void toggleEnabled(Long id) {
        HomeCarouselItem item = carouselItemMapper.selectById(id);
        if (item == null) {
            return;
        }
        item.setEnabled(item.getEnabled() != null && item.getEnabled() == 1 ? 0 : 1);
        carouselItemMapper.updateById(item);
    }

    @Override
    public CarouselItemVO getCarouselDetail(Long id) {
        HomeCarouselItem item = carouselItemMapper.selectById(id);
        if (item == null) {
            throw new RuntimeException("轮播图不存在");
        }
        return toVo(item, findContent(item.getContentId()));
    }

    @Override
    public CarouselItemVO duplicateCarouselItem(Long id) {
        HomeCarouselItem item = carouselItemMapper.selectById(id);
        if (item == null) {
            throw new RuntimeException("轮播图不存在");
        }
        HomeCarouselItem copy = new HomeCarouselItem();
        copy.setConfigId(item.getConfigId());
        copy.setImageType(item.getImageType());
        copy.setCustomImageUrl(item.getCustomImageUrl());
        copy.setContentId(item.getContentId());
        copy.setContentType(item.getContentType());
        copy.setEpisodeId(item.getEpisodeId());
        copy.setChapterId(item.getChapterId());
        copy.setTitle(item.getTitle());
        copy.setSubtitle(item.getSubtitle());
        copy.setBadgeText(item.getBadgeText());
        copy.setBadgeColor(item.getBadgeColor());
        copy.setLinkType(item.getLinkType());
        copy.setLinkTarget(item.getLinkTarget());
        copy.setEnabled(0);
        copy.setStartTime(item.getStartTime());
        copy.setEndTime(item.getEndTime());
        copy.setClickCount(0);
        copy.setExposureCount(0);
        Integer maxSort = carouselItemMapper.selectMaxSortOrder(item.getConfigId());
        copy.setSortOrder(maxSort == null ? 1 : maxSort + 1);
        normalizeSubContentSelection(copy);
        validateSelectionUnique(copy, null);
        carouselItemMapper.insert(copy);
        return toVo(copy, findContent(copy.getContentId()));
    }

    @Override
    public String uploadImage(MultipartFile file, String category) {
        try {
            return fileUploadUtil.uploadImage(file, category);
        } catch (Exception ex) {
            throw new RuntimeException("图片上传失败", ex);
        }
    }

    @Override
    public Result getImageLibrary(Integer page, Integer pageSize, String category) {
        PageResult<Map<String, Object>> result = new PageResult<Map<String, Object>>()
                .setPage(page == null ? 1 : page)
                .setPageSize(pageSize == null ? 10 : pageSize)
                .setTotal(0)
                .setItems(new ArrayList<>());
        return Result.success(result);
    }

    @Override
    public Result getCarouselStats(Long configId, String startDate, String endDate) {
        List<HomeCarouselItem> items = carouselItemMapper.selectList(
                Wrappers.<HomeCarouselItem>lambdaQuery().eq(HomeCarouselItem::getConfigId, configId)
        );
        int totalClick = 0;
        int totalExposure = 0;
        for (HomeCarouselItem item : items) {
            totalClick += item.getClickCount() == null ? 0 : item.getClickCount();
            totalExposure += item.getExposureCount() == null ? 0 : item.getExposureCount();
        }
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalClick", totalClick);
        stats.put("totalExposure", totalExposure);
        stats.put("ctr", totalExposure == 0 ? "0" : String.format("%.2f%%", (totalClick * 100.0) / totalExposure));
        return Result.success(stats);
    }

    @Override
    public void recordClick(Long id) {
        carouselItemMapper.incrementClickCount(id);
    }

    @Override
    public void recordExposure(Long id) {
        carouselItemMapper.incrementExposureCount(id);
    }

    private void normalizeSortOrders(Long configId) {
        if (configId == null) {
            return;
        }
        List<HomeCarouselItem> items = carouselItemMapper.selectList(
                Wrappers.<HomeCarouselItem>lambdaQuery()
                        .eq(HomeCarouselItem::getConfigId, configId)
                        .orderByAsc(HomeCarouselItem::getSortOrder)
                        .orderByAsc(HomeCarouselItem::getId)
        );
        if (items == null || items.isEmpty()) {
            return;
        }
        int expected = 1;
        for (HomeCarouselItem item : items) {
            if (item.getSortOrder() == null || !item.getSortOrder().equals(expected)) {
                item.setSortOrder(expected);
                carouselItemMapper.updateById(item);
            }
            expected++;
        }
    }

    @Override
    public List<CarouselItemVO> getActiveCarouselList(Long configId) {
        LocalDateTime now = LocalDateTime.now();
        List<HomeCarouselItem> items = carouselItemMapper.selectList(
                Wrappers.<HomeCarouselItem>lambdaQuery()
                        .eq(HomeCarouselItem::getConfigId, configId)
                        .eq(HomeCarouselItem::getEnabled, 1)
                        .and(w -> w.isNull(HomeCarouselItem::getStartTime)
                                  .or().le(HomeCarouselItem::getStartTime, now))
                        .and(w -> w.isNull(HomeCarouselItem::getEndTime)
                                  .or().gt(HomeCarouselItem::getEndTime, now))
                        .orderByAsc(HomeCarouselItem::getSortOrder)
        );
        return toVoList(items);
    }

    private void applyDto(HomeCarouselItem item, CarouselItemDTO dto) {
        item.setConfigId(dto.getConfigId());
        item.setImageType(dto.getImageType());
        item.setCustomImageUrl(dto.getCustomImageUrl());
        item.setContentId(dto.getContentId());
        item.setContentType(dto.getContentType());
        item.setEpisodeId(dto.getEpisodeId());
        item.setChapterId(dto.getChapterId());
        item.setTitle(dto.getTitle());
        item.setSubtitle(dto.getSubtitle());
        item.setBadgeText(dto.getBadgeText());
        item.setBadgeColor(dto.getBadgeColor());
        item.setLinkType(dto.getLinkType());
        item.setLinkTarget(dto.getLinkTarget());
        item.setSortOrder(dto.getSortOrder());
        item.setEnabled(dto.getEnabled());
        item.setStartTime(dto.getStartTime());
        item.setEndTime(dto.getEndTime());
    }

    private List<CarouselItemVO> toVoList(List<HomeCarouselItem> items) {
        List<CarouselItemVO> results = new ArrayList<>();
        if (items == null) {
            return results;
        }
        Map<Long, Content> contentMap = loadContentMap(items);
        Map<Long, VideoEpisode> episodeMap = loadEpisodeMap(items);
        Map<Long, ComicChapter> comicChapterMap = loadComicChapterMap(items);
        Map<Long, NovelChapter> novelChapterMap = loadNovelChapterMap(items);
        Map<Long, Long> albumIdMap = loadAlbumIdMapByContentIds(contentMap.values().stream()
                .filter(content -> Objects.equals(content.getContentType(), ContentType.ALBUM.getCode()))
                .map(Content::getId)
                .collect(Collectors.toList()));
        for (HomeCarouselItem item : items) {
            Long resolvedEpisodeId = resolveEpisodeId(item);
            Long resolvedChapterId = resolveChapterId(item);
            VideoEpisode episode = resolvedEpisodeId == null ? null : episodeMap.get(resolvedEpisodeId);
            ComicChapter comicChapter = resolvedChapterId == null ? null : comicChapterMap.get(resolvedChapterId);
            NovelChapter novelChapter = resolvedChapterId == null ? null : novelChapterMap.get(resolvedChapterId);
            if (episode == null && resolvedEpisodeId != null) {
                episode = findEpisode(resolvedEpisodeId);
            }
            if (comicChapter == null && resolvedChapterId != null && ContentType.isAnyOf(item.getContentType(), ContentType.COMIC)) {
                comicChapter = findComicChapter(resolvedChapterId);
            }
            if (novelChapter == null && resolvedChapterId != null && ContentType.isAnyOf(item.getContentType(), ContentType.NOVEL)) {
                novelChapter = findNovelChapter(resolvedChapterId);
            }
            CarouselItemVO vo = toVo(
                    item,
                    contentMap.get(item.getContentId()),
                    resolvedEpisodeId,
                    resolvedChapterId,
                    episode,
                    comicChapter,
                    novelChapter
            );
            if (vo.getAlbumId() == null && Objects.equals(vo.getContentType(), ContentType.ALBUM.getCode())) {
                vo.setAlbumId(albumIdMap.get(item.getContentId()));
            }
            results.add(vo);
        }
        return results;
    }

    private Map<Long, Content> loadContentMap(List<HomeCarouselItem> items) {
        List<Long> contentIds = items.stream()
                .map(HomeCarouselItem::getContentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(contentIds)) {
            return new HashMap<>();
        }
        return contentService.listByIds(contentIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Content::getId, Function.identity(), (a, b) -> a));
    }

    private Content findContent(Long contentId) {
        if (contentId == null) {
            return null;
        }
        return contentService.getById(contentId);
    }

    private VideoEpisode findEpisode(Long episodeId) {
        if (episodeId == null) {
            return null;
        }
        return videoEpisodeMapper.selectById(episodeId);
    }

    private ComicChapter findComicChapter(Long chapterId) {
        if (chapterId == null) {
            return null;
        }
        return comicChapterMapper.selectById(chapterId);
    }

    private NovelChapter findNovelChapter(Long chapterId) {
        if (chapterId == null) {
            return null;
        }
        return novelChapterMapper.selectById(chapterId);
    }

    private Map<Long, VideoEpisode> loadEpisodeMap(List<HomeCarouselItem> items) {
        List<Long> ids = items.stream()
                .map(HomeCarouselItem::getEpisodeId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return videoEpisodeMapper.selectBatchIds(ids).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(VideoEpisode::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, ComicChapter> loadComicChapterMap(List<HomeCarouselItem> items) {
        List<Long> ids = items.stream()
                .filter(item -> ContentType.isAnyOf(item.getContentType(), ContentType.COMIC))
                .map(HomeCarouselItem::getChapterId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return comicChapterMapper.selectBatchIds(ids).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(ComicChapter::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, NovelChapter> loadNovelChapterMap(List<HomeCarouselItem> items) {
        List<Long> ids = items.stream()
                .filter(item -> ContentType.isAnyOf(item.getContentType(), ContentType.NOVEL))
                .map(HomeCarouselItem::getChapterId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        return novelChapterMapper.selectBatchIds(ids).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(NovelChapter::getId, Function.identity(), (a, b) -> a));
    }

    private CarouselItemVO toVo(HomeCarouselItem item, Content content) {
        Long resolvedEpisodeId = resolveEpisodeId(item);
        Long resolvedChapterId = resolveChapterId(item);
        return toVo(
                item,
                content,
                resolvedEpisodeId,
                resolvedChapterId,
                findEpisode(resolvedEpisodeId),
                findComicChapter(resolvedChapterId),
                findNovelChapter(resolvedChapterId)
        );
    }

    private CarouselItemVO toVo(
            HomeCarouselItem item,
            Content content,
            Long resolvedEpisodeId,
            Long resolvedChapterId,
            VideoEpisode episode,
            ComicChapter comicChapter,
            NovelChapter novelChapter
    ) {
        CarouselItemVO vo = new CarouselItemVO();
        vo.setId(item.getId());
        vo.setConfigId(item.getConfigId());
        vo.setImageType(item.getImageType());
        vo.setCustomImageUrl(item.getCustomImageUrl());
        vo.setContentId(item.getContentId());
        vo.setContentType(item.getContentType());
        vo.setEpisodeId(resolvedEpisodeId);
        vo.setChapterId(resolvedChapterId);
        vo.setTitle(item.getTitle());
        vo.setSubtitle(item.getSubtitle());
        vo.setBadgeText(item.getBadgeText());
        vo.setBadgeColor(item.getBadgeColor());
        vo.setLinkType(item.getLinkType());
        vo.setLinkTarget(item.getLinkTarget());
        vo.setSortOrder(item.getSortOrder());
        vo.setEnabled(item.getEnabled());
        vo.setStartTime(item.getStartTime());
        vo.setEndTime(item.getEndTime());
        vo.setClickCount(item.getClickCount());
        vo.setExposureCount(item.getExposureCount());
        vo.setCreatedAt(item.getCreatedAt());
        vo.setUpdatedAt(item.getUpdatedAt());
        if (content != null) {
            vo.setContentTitle(content.getTitle());
            vo.setContentCoverUrl(content.getCoverUrl());
            if (vo.getContentType() == null) {
                vo.setContentType(content.getContentType());
            }
        }
        if (episode != null) {
            vo.setEpisodeTitle(buildEpisodeTitle(episode));
        }
        if (comicChapter != null) {
            vo.setChapterTitle(buildComicChapterTitle(comicChapter));
        } else if (novelChapter != null) {
            vo.setChapterTitle(buildNovelChapterTitle(novelChapter));
        }
        String displayImageUrl = item.getCustomImageUrl();
        if (!StringUtils.hasText(displayImageUrl) && content != null) {
            displayImageUrl = content.getCoverUrl();
        }
        vo.setDisplayImageUrl(displayImageUrl);
        vo.setResolvedLink(item.getLinkTarget());
        vo.setStatusText(item.getEnabled() != null && item.getEnabled() == 1 ? "启用" : "停用");
        vo.setIsActive(item.getEnabled() != null && item.getEnabled() == 1);
        int exposureCount = item.getExposureCount() == null ? 0 : item.getExposureCount();
        int clickCount = item.getClickCount() == null ? 0 : item.getClickCount();
        vo.setCtr(exposureCount == 0 ? "0" : String.format("%.2f%%", (clickCount * 100.0) / exposureCount));
        return vo;
    }

    private String buildEpisodeTitle(VideoEpisode episode) {
        if (episode == null) {
            return null;
        }
        String title = StringUtils.hasText(episode.getTitle()) ? episode.getTitle() : "";
        if (episode.getEpNo() != null) {
            return "第" + episode.getEpNo() + "集" + (StringUtils.hasText(title) ? (" · " + title) : "");
        }
        return title;
    }

    private String buildComicChapterTitle(ComicChapter chapter) {
        if (chapter == null) {
            return null;
        }
        String title = StringUtils.hasText(chapter.getTitle()) ? chapter.getTitle() : "";
        if (chapter.getChapterNo() != null) {
            return "第" + chapter.getChapterNo() + "话" + (StringUtils.hasText(title) ? (" · " + title) : "");
        }
        return title;
    }

    private String buildNovelChapterTitle(NovelChapter chapter) {
        if (chapter == null) {
            return null;
        }
        String title = StringUtils.hasText(chapter.getTitle()) ? chapter.getTitle() : "";
        if (chapter.getChapterIndex() != null) {
            return "第" + chapter.getChapterIndex() + "章" + (StringUtils.hasText(title) ? (" · " + title) : "");
        }
        return title;
    }

    private Map<Long, Long> loadAlbumIdMapByContentIds(List<Long> contentIds) {
        if (CollectionUtils.isEmpty(contentIds)) {
            return new HashMap<>();
        }
        List<Music> musics = musicMapper.selectBatchIds(contentIds);
        Map<Long, String> albumTitleByContent = musics.stream()
                .filter(Objects::nonNull)
                .filter(music -> StringUtils.hasText(music.getAlbum()))
                .collect(Collectors.toMap(Music::getId, Music::getAlbum, (a, b) -> a));
        if (albumTitleByContent.isEmpty()) {
            return new HashMap<>();
        }
        List<String> titles = albumTitleByContent.values().stream().distinct().collect(Collectors.toList());
        Map<String, Long> albumIdByTitle = albumMapper.selectList(
                        Wrappers.<Album>lambdaQuery()
                                .in(Album::getTitle, titles)
                                .eq(Album::getIsDeleted, 0))
                .stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Album::getTitle, Album::getId, (a, b) -> a));
        Map<Long, Long> albumIdMap = new HashMap<>();
        for (Map.Entry<Long, String> entry : albumTitleByContent.entrySet()) {
            Long albumId = albumIdByTitle.get(entry.getValue());
            if (albumId != null) {
                albumIdMap.put(entry.getKey(), albumId);
            }
        }
        return albumIdMap;
    }

    private void normalizeSubContentSelection(HomeCarouselItem item) {
        if (item == null) {
            return;
        }
        boolean isEpisodeType = ContentType.isAnyOf(item.getContentType(), ContentType.ANIME, ContentType.VIDEO);
        boolean isChapterType = ContentType.isAnyOf(item.getContentType(), ContentType.COMIC, ContentType.NOVEL);
        if (isEpisodeType) {
            item.setChapterId(null);
            if (item.getEpisodeId() == null) {
                item.setEpisodeId(findLatestEpisodeId(item.getContentId()));
            }
            return;
        }
        if (isChapterType) {
            item.setEpisodeId(null);
            if (item.getChapterId() == null) {
                item.setChapterId(findLatestChapterId(item.getContentType(), item.getContentId()));
            }
            return;
        }
        item.setEpisodeId(null);
        item.setChapterId(null);
    }

    private Long resolveEpisodeId(HomeCarouselItem item) {
        if (item == null) {
            return null;
        }
        if (!ContentType.isAnyOf(item.getContentType(), ContentType.ANIME, ContentType.VIDEO)) {
            return null;
        }
        if (item.getEpisodeId() != null) {
            return item.getEpisodeId();
        }
        return findLatestEpisodeId(item.getContentId());
    }

    private Long resolveChapterId(HomeCarouselItem item) {
        if (item == null) {
            return null;
        }
        if (!ContentType.isAnyOf(item.getContentType(), ContentType.COMIC, ContentType.NOVEL)) {
            return null;
        }
        if (item.getChapterId() != null) {
            return item.getChapterId();
        }
        return findLatestChapterId(item.getContentType(), item.getContentId());
    }

    private Long findLatestEpisodeId(Long contentId) {
        if (contentId == null) {
            return null;
        }
        VideoEpisode latest = videoEpisodeMapper.selectOne(
                Wrappers.<VideoEpisode>lambdaQuery()
                        .eq(VideoEpisode::getContentId, contentId)
                        .orderByDesc(VideoEpisode::getEpNo)
                        .orderByDesc(VideoEpisode::getPublishTime)
                        .orderByDesc(VideoEpisode::getId)
                        .last("LIMIT 1")
        );
        return latest == null ? null : latest.getId();
    }

    private Long findLatestChapterId(Integer contentType, Long contentId) {
        if (contentId == null) {
            return null;
        }
        if (ContentType.isAnyOf(contentType, ContentType.COMIC)) {
            ComicChapter latest = comicChapterMapper.selectOne(
                    Wrappers.<ComicChapter>lambdaQuery()
                            .eq(ComicChapter::getContentId, contentId)
                            .orderByDesc(ComicChapter::getChapterNo)
                            .orderByDesc(ComicChapter::getPublishTime)
                            .orderByDesc(ComicChapter::getId)
                            .last("LIMIT 1")
            );
            return latest == null ? null : latest.getId();
        }
        if (ContentType.isAnyOf(contentType, ContentType.NOVEL)) {
            NovelChapter latest = novelChapterMapper.selectOne(
                    Wrappers.<NovelChapter>lambdaQuery()
                            .eq(NovelChapter::getNovelId, contentId)
                            .orderByDesc(NovelChapter::getChapterIndex)
                            .orderByDesc(NovelChapter::getPublishTime)
                            .orderByDesc(NovelChapter::getId)
                            .last("LIMIT 1")
            );
            return latest == null ? null : latest.getId();
        }
        return null;
    }

    private void validateSelectionUnique(HomeCarouselItem item, Long excludeId) {
        if (item == null || item.getConfigId() == null || item.getContentId() == null) {
            return;
        }
        boolean isEpisodeType = ContentType.isAnyOf(item.getContentType(), ContentType.ANIME, ContentType.VIDEO);
        boolean isChapterType = ContentType.isAnyOf(item.getContentType(), ContentType.COMIC, ContentType.NOVEL);

        LambdaQueryWrapper<HomeCarouselItem> query = Wrappers.<HomeCarouselItem>lambdaQuery()
                .eq(HomeCarouselItem::getConfigId, item.getConfigId())
                .eq(HomeCarouselItem::getContentId, item.getContentId())
                .eq(item.getContentType() != null, HomeCarouselItem::getContentType, item.getContentType())
                .ne(excludeId != null, HomeCarouselItem::getId, excludeId);

        if (isEpisodeType) {
            if (item.getEpisodeId() == null) {
                query.isNull(HomeCarouselItem::getEpisodeId);
            } else {
                query.eq(HomeCarouselItem::getEpisodeId, item.getEpisodeId());
            }
        } else if (isChapterType) {
            if (item.getChapterId() == null) {
                query.isNull(HomeCarouselItem::getChapterId);
            } else {
                query.eq(HomeCarouselItem::getChapterId, item.getChapterId());
            }
        } else {
            query.isNull(HomeCarouselItem::getEpisodeId).isNull(HomeCarouselItem::getChapterId);
        }

        Integer exists = carouselItemMapper.selectCount(query);
        if (exists != null && exists > 0) {
            if (isEpisodeType) {
                throw new RuntimeException("同一内容的同一分集已存在，不能重复添加");
            }
            if (isChapterType) {
                throw new RuntimeException("同一内容的同一章节已存在，不能重复添加");
            }
            throw new RuntimeException("该内容已存在，不能重复添加");
        }
    }

    private void cleanupCustomImage(String oldUrl, String newUrl, Integer oldType, Integer newType) {
        if (!StringUtils.hasText(oldUrl)) {
            return;
        }
        if (Objects.equals(oldUrl, newUrl)) {
            return;
        }
        if (!shouldDeleteOldImage(oldType, newType)) {
            return;
        }
        if (fileUploadUtil.isManagedUrl(oldUrl)) {
            fileUploadUtil.deleteFile(oldUrl);
        }
    }

    private void cleanupCustomImageOnDelete(String oldUrl, Integer imageType) {
        if (!StringUtils.hasText(oldUrl)) {
            return;
        }
        if (!isUploadImage(imageType)) {
            return;
        }
        if (fileUploadUtil.isManagedUrl(oldUrl)) {
            fileUploadUtil.deleteFile(oldUrl);
        }
    }

    private boolean shouldDeleteOldImage(Integer oldType, Integer newType) {
        if (!isUploadImage(newType)) {
            return false;
        }
        return isUploadImage(oldType);
    }

    private boolean isUploadImage(Integer imageType) {
        return imageType != null && imageType == IMAGE_TYPE_UPLOAD;
    }
}
