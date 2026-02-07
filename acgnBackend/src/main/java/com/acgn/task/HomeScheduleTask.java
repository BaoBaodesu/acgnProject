package com.acgn.task;

import com.acgn.entity.HomeCarouselItem;
import com.acgn.entity.HomeRecommendationItem;
import com.acgn.mapper.HomeCarouselItemMapper;
import com.acgn.mapper.HomeRecommendationItemMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HomeScheduleTask {

    private final HomeCarouselItemMapper carouselItemMapper;
    private final HomeRecommendationItemMapper recommendationItemMapper;

    @Scheduled(cron = "0 0 * * * ?")
    public void checkScheduledItems() {
        LocalDateTime now = LocalDateTime.now();

        QueryWrapper<HomeCarouselItem> enableWrapper = new QueryWrapper<>();
        enableWrapper.eq("enabled", 0)
                .le("start_time", now)
                .and(w -> w.isNull("end_time").or().gt("end_time", now));

        List<HomeCarouselItem> toEnable = carouselItemMapper.selectList(enableWrapper);
        for (HomeCarouselItem item : toEnable) {
            item.setEnabled(1);
            carouselItemMapper.updateById(item);
        }

        QueryWrapper<HomeCarouselItem> disableWrapper = new QueryWrapper<>();
        disableWrapper.eq("enabled", 1)
                .isNotNull("end_time")
                .lt("end_time", now);

        List<HomeCarouselItem> toDisable = carouselItemMapper.selectList(disableWrapper);
        for (HomeCarouselItem item : toDisable) {
            item.setEnabled(0);
            carouselItemMapper.updateById(item);
        }

        QueryWrapper<HomeRecommendationItem> recEnableWrapper = new QueryWrapper<>();
        recEnableWrapper.eq("enabled", 0)
                .le("start_time", now)
                .and(w -> w.isNull("end_time").or().gt("end_time", now));

        List<HomeRecommendationItem> recToEnable = recommendationItemMapper.selectList(recEnableWrapper);
        for (HomeRecommendationItem item : recToEnable) {
            item.setEnabled(1);
            recommendationItemMapper.updateById(item);
        }

        QueryWrapper<HomeRecommendationItem> recDisableWrapper = new QueryWrapper<>();
        recDisableWrapper.eq("enabled", 1)
                .isNotNull("end_time")
                .lt("end_time", now);

        List<HomeRecommendationItem> recToDisable = recommendationItemMapper.selectList(recDisableWrapper);
        for (HomeRecommendationItem item : recToDisable) {
            item.setEnabled(0);
            recommendationItemMapper.updateById(item);
        }
    }
}
