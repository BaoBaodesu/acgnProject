package com.acgn.service.impl.vip;

import com.acgn.entity.User;
import com.acgn.mapper.UserMapper;
import com.acgn.service.vip.VipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
@RequiredArgsConstructor
public class VipServiceImpl implements VipService {

    private final UserMapper userMapper;

    @Override
    public boolean isVip(Long uid) {
        User user = findUser(uid);
        if (user == null) {
            return false;
        }
        if (user.getVip() == null || user.getVip() == 0) {
            return false;
        }
        Date expireTime = user.getVipExpireTime();
        return expireTime != null && expireTime.after(new Date());
    }

    @Override
    public Date getVipExpireTime(Long uid) {
        User user = findUser(uid);
        return user != null ? user.getVipExpireTime() : null;
    }

    private User findUser(Long uid) {
        if (uid == null) {
            return null;
        }
        return userMapper.selectById(uid);
    }
}
