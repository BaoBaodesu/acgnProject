package com.acgn.modules.game.admin.service.impl;

import com.acgn.dto.game.PageResult;
import com.acgn.modules.game.admin.mapper.GamePlatformMapper;
import com.acgn.modules.game.admin.service.GamePlatformAdminService;
import com.acgn.modules.game.admin.vo.GamePlatformOptionVO;
import com.acgn.modules.game.entity.GamePlatform;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class GamePlatformAdminServiceImpl implements GamePlatformAdminService {

    private final GamePlatformMapper gamePlatformMapper;

    @Override
    public List<GamePlatformOptionVO> listAllEnabled() {
        List<GamePlatform> platforms = gamePlatformMapper.selectList(new LambdaQueryWrapper<GamePlatform>()
                .eq(GamePlatform::getEnabled, Boolean.TRUE)
                .orderByAsc(GamePlatform::getSortOrder));
        return platforms.stream().map(platform -> {
            GamePlatformOptionVO vo = new GamePlatformOptionVO();
            vo.setCode(platform.getCode());
            vo.setName(platform.getName());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public PageResult<GamePlatform> pagePlatform(String keyword, Integer pageNo, Integer pageSize) {
        int pageIndex = pageNo == null ? 1 : pageNo;
        int size = pageSize == null ? 20 : pageSize;
        LambdaQueryWrapper<GamePlatform> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(GamePlatform::getName, keyword).or().like(GamePlatform::getCode, keyword));
        }
        wrapper.orderByAsc(GamePlatform::getSortOrder);

        Page<GamePlatform> page = gamePlatformMapper.selectPage(new Page<>(pageIndex, size), wrapper);
        if (page.getTotal() == 0 || CollectionUtils.isEmpty(page.getRecords())) {
            return PageResult.empty(pageIndex, size);
        }
        return new PageResult<GamePlatform>()
                .setTotal(page.getTotal())
                .setPage(pageIndex)
                .setPageSize(size)
                .setItems(page.getRecords());
    }

    @Override
    public void createPlatform(GamePlatform platform) {
        validatePlatform(platform);
        gamePlatformMapper.insert(platform);
    }

    @Override
    public void updatePlatform(GamePlatform platform) {
        Assert.notNull(platform.getId(), "平台ID不能为空");
        validatePlatform(platform);
        gamePlatformMapper.updateById(platform);
    }

    @Override
    public void updateEnabled(Long id, Boolean enabled) {
        Assert.notNull(id, "平台ID不能为空");
        Assert.notNull(enabled, "enabled不能为空");
        GamePlatform platform = new GamePlatform();
        platform.setId(id);
        platform.setEnabled(enabled);
        gamePlatformMapper.updateById(platform);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLogic(Long id) {
        Assert.notNull(id, "平台ID不能为空");
        GamePlatform platform = gamePlatformMapper.selectById(id);
        if (platform == null) {
            return;
        }
        platform.setEnabled(Boolean.FALSE);
        gamePlatformMapper.updateById(platform);
    }

    private void validatePlatform(GamePlatform platform) {
        Assert.hasText(platform.getCode(), "平台编码不能为空");
        Assert.hasText(platform.getName(), "平台名称不能为空");
        if (platform.getEnabled() == null) {
            platform.setEnabled(Boolean.TRUE);
        }
    }
}
