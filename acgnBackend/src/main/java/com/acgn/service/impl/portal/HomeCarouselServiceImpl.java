package com.acgn.service.impl.portal;

import com.acgn.common.Result;
import com.acgn.dto.CarouselItemDTO;
import com.acgn.dto.PageResult;
import com.acgn.entity.Album;
import com.acgn.entity.Content;
import com.acgn.entity.HomeCarouselItem;
import com.acgn.entity.Music;
import com.acgn.mapper.AlbumMapper;
import com.acgn.mapper.HomeCarouselItemMapper;
import com.acgn.mapper.MusicMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.portal.HomeCarouselService;
import com.acgn.service.storage.StorageService;
import com.acgn.util.FileUploadUtil;
import com.acgn.vo.CarouselItemVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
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
    private final StorageService storageService;
    private final ContentService contentService;
    private final MusicMapper musicMapper;
    private final AlbumMapper albumMapper;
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
    public CarouselItemVO addCarouselItem(CarouselItemDTO dto) {
        HomeCarouselItem item = new HomeCarouselItem();
        applyDto(item, dto);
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
        carouselItemMapper.updateById(item);
        cleanupCustomImage(oldCustomImageUrl, item.getCustomImageUrl(), oldImageType, item.getImageType());
        return toVo(item, findContent(item.getContentId()));
    }

    @Override
    public void deleteCarouselItem(Long id) {
        HomeCarouselItem item = carouselItemMapper.selectById(id);
        carouselItemMapper.deleteById(id);
        if (item != null) {
            cleanupCustomImageOnDelete(item.getCustomImageUrl(), item.getImageType());
        }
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
        carouselItemMapper.insert(copy);
        return toVo(copy, findContent(copy.getContentId()));
    }

    @Override
    public String uploadImage(MultipartFile file, String category) {
        try {
            String normalizedCategory = StringUtils.hasText(category)
                    ? "home-" + category.trim().toLowerCase()
                    : "home";
            String fileNameHint = StringUtils.hasText(category) ? category.trim() : "home";
            return storageService.saveCover(file, normalizedCategory, null, fileNameHint);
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

    @Override
    public List<CarouselItemVO> getActiveCarouselList(Long configId) {
        LocalDateTime now = LocalDateTime.now();
        List<HomeCarouselItem> items = carouselItemMapper.selectList(
                Wrappers.<HomeCarouselItem>lambdaQuery()
                        .eq(HomeCarouselItem::getConfigId, configId)
                        .eq(HomeCarouselItem::getEnabled, 1)
                        .le(HomeCarouselItem::getStartTime, now)
                        .and(w -> w.isNull(HomeCarouselItem::getEndTime).or().gt(HomeCarouselItem::getEndTime, now))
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
        Map<Long, Long> albumIdMap = loadAlbumIdMapByContentIds(contentMap.values().stream()
                .filter(content -> Objects.equals(content.getContentType(), 6))
                .map(Content::getId)
                .collect(Collectors.toList()));
        for (HomeCarouselItem item : items) {
            CarouselItemVO vo = toVo(item, contentMap.get(item.getContentId()));
            if (vo.getAlbumId() == null && Objects.equals(vo.getContentType(), 6)) {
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

    private CarouselItemVO toVo(HomeCarouselItem item, Content content) {
        CarouselItemVO vo = new CarouselItemVO();
        vo.setId(item.getId());
        vo.setConfigId(item.getConfigId());
        vo.setImageType(item.getImageType());
        vo.setCustomImageUrl(item.getCustomImageUrl());
        vo.setContentId(item.getContentId());
        vo.setContentType(item.getContentType());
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
