package com.acgn.controller.admin;

import com.acgn.common.Result;
import com.acgn.dto.CarouselItemDTO;
import com.acgn.service.portal.HomeCarouselService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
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
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result list(@RequestParam Long configId,
                      @RequestParam(defaultValue = "1") Integer page,
                      @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.success(homeCarouselService.getCarouselPage(configId, page, pageSize));
    }

    @PostMapping("/admin/home/carousel/{id}/move")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result move(@PathVariable Long id, @RequestParam String direction) {
        homeCarouselService.moveCarouselItem(id, direction);
        return Result.success("排序已更新");
    }

    @PostMapping("/admin/home/carousel")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result add(@RequestBody CarouselItemDTO dto) {
        return Result.success(homeCarouselService.addCarouselItem(dto));
    }

    @PutMapping("/admin/home/carousel/{id}")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result update(@PathVariable Long id, @RequestBody CarouselItemDTO dto) {
        dto.setId(id);
        return Result.success(homeCarouselService.updateCarouselItem(dto));
    }

    @DeleteMapping("/admin/home/carousel/{id}")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result delete(@PathVariable Long id) {
        homeCarouselService.deleteCarouselItem(id);
        return Result.success("删除成功");
    }

    @PostMapping("/admin/home/carousel/sort")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result sort(@RequestBody List<Long> ids) {
        homeCarouselService.sortCarouselItems(ids);
        return Result.success("排序已更新");
    }

    @PostMapping("/admin/home/carousel/{id}/toggle")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result toggleEnabled(@PathVariable Long id) {
        homeCarouselService.toggleEnabled(id);
        return Result.success("状态已更新");
    }

    @GetMapping("/admin/home/carousel/{id}")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result detail(@PathVariable Long id) {
        return Result.success(homeCarouselService.getCarouselDetail(id));
    }

    @PostMapping("/admin/home/carousel/{id}/duplicate")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result duplicate(@PathVariable Long id) {
        return Result.success(homeCarouselService.duplicateCarouselItem(id));
    }

    @PostMapping("/admin/home/carousel/upload")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result upload(@RequestParam("file") MultipartFile file,
                         @RequestParam(defaultValue = "carousel") String category) {
        return Result.success(homeCarouselService.uploadImage(file, category));
    }

    @GetMapping("/admin/home/carousel/images")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
    public Result imageLibrary(@RequestParam(defaultValue = "1") Integer page,
                               @RequestParam(defaultValue = "10") Integer pageSize,
                               @RequestParam(required = false) String category) {
        return homeCarouselService.getImageLibrary(page, pageSize, category);
    }

    @GetMapping("/admin/home/carousel/stats")
    @PreAuthorize("hasAuthority('PERM_CONTENT_WRITE')")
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
