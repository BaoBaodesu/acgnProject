package com.acgn.modules.game.admin.service;

import com.acgn.dto.game.PageResult;
import com.acgn.modules.game.admin.entity.GamePlatform;
import com.acgn.modules.game.admin.mapper.GamePlatformMapper;
import com.acgn.modules.game.admin.vo.GamePlatformOptionVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GamePlatformAdminServiceImpl implements GamePlatformAdminService {

    private final GamePlatformMapper platformMapper;

    @Override
    public List<GamePlatformOptionVO> listAllEnabled() {
        List<GamePlatform> platforms = platformMapper.selectList(new LambdaQueryWrapper<GamePlatform>()
                .eq(GamePlatform::getEnabled, Boolean.TRUE)
                .orderByAsc(GamePlatform::getSortOrder));
        if (CollectionUtils.isEmpty(platforms)) {
            return java.util.Collections.emptyList();
        }
        return platforms.stream().map(platform -> {
            GamePlatformOptionVO vo = new GamePlatformOptionVO();
            vo.setCode(platform.getCode());
            vo.setName(platform.getName());
            vo.setVendor(platform.getVendor());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public PageResult<GamePlatform> pagePlatform(String keyword, Integer pageNo, Integer pageSize) {
        int page = pageNo == null ? 1 : pageNo;
        int size = pageSize == null ? 20 : pageSize;
        Page<GamePlatform> mpPage = new Page<>(page, size);
        LambdaQueryWrapper<GamePlatform> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(GamePlatform::getName, keyword)
                    .or().like(GamePlatform::getCode, keyword));
        }
        wrapper.orderByAsc(GamePlatform::getSortOrder);
        Page<GamePlatform> result = platformMapper.selectPage(mpPage, wrapper);
        return new PageResult<GamePlatform>()
                .setTotal(result.getTotal())
                .setPage((int) result.getCurrent())
                .setPageSize((int) result.getSize())
                .setItems(result.getRecords());
    }

    @Override
    public void createPlatform(GamePlatform platform) {
        validatePlatform(platform, false);
        if (platform.getEnabled() == null) {
            platform.setEnabled(Boolean.TRUE);
        }
        platformMapper.insert(platform);
    }

    @Override
    public void updatePlatform(GamePlatform platform) {
        validatePlatform(platform, true);
        GamePlatform existing = platformMapper.selectById(platform.getId());
        if (existing == null) {
            throw new IllegalArgumentException("平台不存在");
        }
        platformMapper.updateById(platform);
    }

    @Override
    public void updateEnabled(Long id, Boolean enabled) {
        if (id == null || enabled == null) {
            throw new IllegalArgumentException("缺少必要参数");
        }
        GamePlatform update = new GamePlatform();
        update.setId(id);
        update.setEnabled(enabled);
        platformMapper.updateById(update);
    }

    @Override
    public void deleteLogic(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("缺少平台ID");
        }
        GamePlatform update = new GamePlatform();
        update.setId(id);
        update.setEnabled(Boolean.FALSE);
        platformMapper.updateById(update);
    }

    private void validatePlatform(GamePlatform platform, boolean requireId) {
        if (platform == null) {
            throw new IllegalArgumentException("平台信息不能为空");
        }
        if (requireId && platform.getId() == null) {
            throw new IllegalArgumentException("缺少平台ID");
        }
        if (!StringUtils.hasText(platform.getCode())) {
            throw new IllegalArgumentException("平台编码不能为空");
        }
        if (!StringUtils.hasText(platform.getName())) {
            throw new IllegalArgumentException("平台名称不能为空");
        }
        LambdaQueryWrapper<GamePlatform> duplicateWrapper = new LambdaQueryWrapper<GamePlatform>()
                .eq(GamePlatform::getCode, platform.getCode());
        if (platform.getId() != null) {
            duplicateWrapper.ne(GamePlatform::getId, platform.getId());
        }
        Integer count = platformMapper.selectCount(duplicateWrapper);
        if (count != null && count > 0) {
            throw new IllegalArgumentException("平台编码已存在");
        }
    }
}
