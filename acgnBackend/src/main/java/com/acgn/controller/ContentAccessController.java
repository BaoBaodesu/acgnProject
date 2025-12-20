package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.content.ContentAccessDTO;
import com.acgn.entity.Content;
import com.acgn.entity.UserAction;
import com.acgn.entity.enums.UserActionType;
import com.acgn.mapper.UserActionMapper;
import com.acgn.service.content.ContentService;
import com.acgn.service.points.PointsService;
import com.acgn.service.vip.VipService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/content")
@RequiredArgsConstructor
public class ContentAccessController {

    private final ContentService contentService;
    private final VipService vipService;
    private final PointsService pointsService;
    private final UserActionMapper userActionMapper;
    private final LoginUserProvider loginUserProvider;

    @GetMapping("/{contentId}/access")
    public CustomResponse<ContentAccessDTO> access(@PathVariable("contentId") Long contentId) {
        Content content = contentService.getById(contentId);
        if (content == null) {
            return CustomResponse.error(404, "内容不存在");
        }
        Long uid = loginUserProvider.getCurrentUserIdOrNull();
        return CustomResponse.success(buildAccessInfo(content, uid));
    }

    @PostMapping("/{contentId}/unlock")
    public CustomResponse<ContentAccessDTO> unlockWithPoints(@PathVariable("contentId") Long contentId) {
        Long uid = loginUserProvider.getCurrentUserId();
        Content content = contentService.getById(contentId);
        if (content == null) {
            return CustomResponse.error(404, "内容不存在");
        }
        int price = content.getPricePoints() == null ? 0 : content.getPricePoints();
        if (price <= 0) {
            return CustomResponse.error("该内容无需点数解锁");
        }
        boolean vipOnly = content.getVipOnly() != null && content.getVipOnly() == 1;
        if (vipOnly && !vipService.isVip(uid)) {
            return CustomResponse.error("该内容为会员专享");
        }
        int contentType = content.getContentType() == null ? 0 : content.getContentType();
        UserAction existing = userActionMapper.selectOneByUidAndContent(
                uid, contentId, contentType, UserActionType.UNLOCK_CONTENT.getCode());
        if (existing != null) {
            return CustomResponse.success(buildAccessInfo(content, uid));
        }
        pointsService.spendPoints(uid, price, "SPEND", contentId, "点数解锁内容");
        UserAction record = new UserAction();
        record.setUid(uid);
        record.setContentId(contentId);
        record.setContentType(contentType);
        record.setAction(UserActionType.UNLOCK_CONTENT.getCode());
        record.setCreatedAt(LocalDateTime.now());
        userActionMapper.insert(record);
        return CustomResponse.success(buildAccessInfo(content, uid));
    }

    private ContentAccessDTO buildAccessInfo(Content content, Long uid) {
        boolean vipOnly = content.getVipOnly() != null && content.getVipOnly() == 1;
        int pricePoints = content.getPricePoints() == null ? 0 : content.getPricePoints();
        boolean isVip = uid != null && vipService.isVip(uid);
        int contentType = content.getContentType() == null ? 0 : content.getContentType();
        boolean unlocked = false;
        if (uid != null) {
            UserAction unlockedRecord = userActionMapper.selectOneByUidAndContent(
                    uid, content.getId(), contentType, UserActionType.UNLOCK_CONTENT.getCode());
            unlocked = unlockedRecord != null;
        }
        ContentAccessDTO dto = new ContentAccessDTO();
        dto.setContentId(content.getId());
        dto.setContentType(contentType);
        dto.setVipOnly(vipOnly);
        dto.setPricePoints(pricePoints);
        dto.setUnlocked(unlocked);
        dto.setVip(isVip);
        dto.setVipExpireTime(uid != null ? vipService.getVipExpireTime(uid) : null);
        dto.setPointsBalance(uid != null ? pointsService.getBalance(uid) : null);
        boolean passVip = !vipOnly || isVip;
        boolean passPrice = pricePoints <= 0 || unlocked || isVip;
        dto.setAccessible(passVip && passPrice);
        return dto;
    }
}
