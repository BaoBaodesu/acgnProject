package com.acgn.modules.game.admin.service.impl;

import com.acgn.dto.game.PageResult;
import com.acgn.modules.game.admin.mapper.GamePlatformMapper;
import com.acgn.modules.game.admin.service.GamePlatformAdminService;
import com.acgn.modules.game.admin.vo.GamePlatformOptionVO;
import com.acgn.modules.game.entity.GamePlatform;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class GamePlatformAdminServiceImpl implements GamePlatformAdminService {

    private final GamePlatformMapper gamePlatformMapper;

    @Override
    public List<GamePlatformOptionVO> listAllEnabled() {
        List<GamePlatform> platforms = gamePlatformMapper.selectList(new LambdaQueryWrapper<GamePlatform>()
                .orderByAsc(GamePlatform::getId));
        return platforms.stream().map(platform -> {
            GamePlatformOptionVO vo = new GamePlatformOptionVO();
            vo.setCode(platform.getCode());
            vo.setName(platform.getName());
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
            wrapper.like(GamePlatform::getName, keyword).or().like(GamePlatform::getCode, keyword);
        }
        wrapper.orderByAsc(GamePlatform::getId);
        IPage<GamePlatform> result = gamePlatformMapper.selectPage(mpPage, wrapper);
        return new PageResult<GamePlatform>()
                .setPage(page)
                .setPageSize(size)
                .setTotal(result.getTotal())
                .setItems(result.getRecords());
    }

    @Override
    public void createPlatform(GamePlatform platform) {
        gamePlatformMapper.insert(platform);
    }

    @Override
    public void updatePlatform(GamePlatform platform) {
        gamePlatformMapper.updateById(platform);
    }

    @Override
    public void updateEnabled(Long id, Boolean enabled) {
        // Enabled flag not persisted in current schema; no-op to maintain compatibility.
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLogic(Long id) {
        gamePlatformMapper.deleteById(id);
    }
}
