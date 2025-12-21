package com.acgn.controller;

import com.acgn.common.CustomResponse;
import com.acgn.common.LoginUserProvider;
import com.acgn.dto.user.VipStatusVO;
import com.acgn.entity.User;
import com.acgn.service.user.UserService;
import com.acgn.service.vip.VipService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/vip")
@RequiredArgsConstructor
public class VipController {

    private final VipService vipService;
    private final UserService userService;
    private final LoginUserProvider loginUserProvider;

    @GetMapping("/status")
    public CustomResponse<VipStatusVO> status() {
        Long uid = loginUserProvider.getCurrentUserId();
        User user = userService.getById(uid);
        if (user == null) {
            return CustomResponse.error("用户不存在");
        }

        VipStatusVO vo = new VipStatusVO();
        vo.setVip(vipService.isVip(uid));
        vo.setVipExpireTime(vipService.getVipExpireTime(uid));
        vo.setPointsBalance(user.getPointsBalance() == null ? 0 : user.getPointsBalance());
        return CustomResponse.success(vo);
    }
}
