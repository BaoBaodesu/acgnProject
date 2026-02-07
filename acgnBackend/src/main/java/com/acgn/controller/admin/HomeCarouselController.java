package com.acgn.controller.admin;

import com.acgn.common.Result;
import com.acgn.dto.CarouselItemDTO;
import com.acgn.service.portal.HomeCarouselService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class HomeCarouselController {

    private final HomeCarouselService homeCarouselService;

    @GetMapping("/admin/home/carousel/list")
    public Result list(@RequestParam Long configId) {
        return Result.success(homeCarouselService.getCarouselList(configId));
    }

    @PostMapping("/admin/home/carousel")
    public Result add(@RequestBody CarouselItemDTO dto) {
        return Result.success(homeCarouselService.addCarouselItem(dto));
    }

    @PutMapping("/admin/home/carousel/{id}")
    public Result update(@PathVariable Long id, @RequestBody CarouselItemDTO dto) {
        dto.setId(id);
        return Result.success(homeCarouselService.updateCarouselItem(dto));
    }

    @DeleteMapping("/admin/home/carousel/{id}")
    public Result delete(@PathVariable Long id) {
        homeCarouselService.deleteCarouselItem(id);
        return Result.success("删除成功");
    }

    @PostMapping("/admin/home/carousel/sort")
    public Result sort(@RequestBody List<Long> ids) {
        homeCarouselService.sortCarouselItems(ids);
        return Result.success("排序已更新");
    }

    @PostMapping("/admin/home/carousel/{id}/toggle")
    public Result toggleEnabled(@PathVariable Long id) {
        homeCarouselService.toggleEnabled(id);
        return Result.success("状态已更新");
    }

    @GetMapping("/admin/home/carousel/{id}")
    public Result detail(@PathVariable Long id) {
        return Result.success(homeCarouselService.getCarouselDetail(id));
    }

    @PostMapping("/admin/home/carousel/{id}/duplicate")
    public Result duplicate(@PathVariable Long id) {
        return Result.success(homeCarouselService.duplicateCarouselItem(id));
    }

    @PostMapping("/admin/home/carousel/upload")
    public Result upload(@RequestParam("file") MultipartFile file,
                         @RequestParam(defaultValue = "carousel") String category) {
        return Result.success(homeCarouselService.uploadImage(file, category));
    }

    @GetMapping("/admin/home/carousel/images")
    public Result imageLibrary(@RequestParam(defaultValue = "1") Integer page,
                               @RequestParam(defaultValue = "10") Integer pageSize,
                               @RequestParam(required = false) String category) {
        return homeCarouselService.getImageLibrary(page, pageSize, category);
    }

    @GetMapping("/admin/home/carousel/stats")
    public Result stats(@RequestParam Long configId,
                        @RequestParam(required = false) String startDate,
                        @RequestParam(required = false) String endDate) {
        return homeCarouselService.getCarouselStats(configId, startDate, endDate);
    }

    @PostMapping("/carousel/{id}/click")
    public Result recordClick(@PathVariable Long id) {
        homeCarouselService.recordClick(id);
        return Result.success("点击已记录");
    }

    @PostMapping("/carousel/{id}/exposure")
    public Result recordExposure(@PathVariable Long id) {
        homeCarouselService.recordExposure(id);
        return Result.success("曝光已记录");
    }
}
