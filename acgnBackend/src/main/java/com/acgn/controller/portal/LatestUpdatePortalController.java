package com.acgn.controller.portal;

import com.acgn.common.CustomResponse;
import com.acgn.dto.LatestUpdateItemDTO;
import com.acgn.dto.PageResult;
import com.acgn.service.portal.LatestUpdateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/portal/latest")
@RequiredArgsConstructor
public class LatestUpdatePortalController {

    private final LatestUpdateService latestUpdateService;

    @GetMapping
    public CustomResponse<PageResult<LatestUpdateItemDTO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return CustomResponse.success(latestUpdateService.page(page, pageSize));
    }
}
