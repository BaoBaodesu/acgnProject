package com.acgn.service.impl.member;

import com.acgn.dto.member.MemberPointsLogQueryDTO;
import com.acgn.entity.PointsLog;
import com.acgn.mapper.PointsLogMapper;
import com.acgn.service.member.MemberPointsService;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.member.MemberPointsLogItemVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MemberPointsServiceImpl implements MemberPointsService {

    private static final String CHANGE_TYPE_BONUS = "BONUS";

    private final PointsLogMapper pointsLogMapper;

    @Override
    public PageResponse<MemberPointsLogItemVO> pageMyPointsLogs(Long userId, MemberPointsLogQueryDTO queryDTO) {
        long pageNo = safePage(queryDTO == null ? null : queryDTO.getPage(), 1L);
        long pageSize = safeSize(queryDTO == null ? null : queryDTO.getSize(), 10L);

        LambdaQueryWrapper<PointsLog> wrapper = new LambdaQueryWrapper<PointsLog>()
                .eq(PointsLog::getUid, userId)
                .eq(PointsLog::getChangeType, CHANGE_TYPE_BONUS)
                .orderByDesc(PointsLog::getCreateTime)
                .orderByDesc(PointsLog::getId);

        Page<PointsLog> page = pointsLogMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<PointsLog> records = page.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResponse.of(Collections.<MemberPointsLogItemVO>emptyList(), page.getTotal(), page.getCurrent(), page.getSize());
        }

        List<MemberPointsLogItemVO> list = records.stream().map(this::toItem).collect(Collectors.toList());
        return PageResponse.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private MemberPointsLogItemVO toItem(PointsLog log) {
        MemberPointsLogItemVO vo = new MemberPointsLogItemVO();
        vo.setId(log.getId());
        vo.setChangeType(log.getChangeType());
        vo.setChangeTypeText(resolveChangeTypeText(log.getChangeType()));
        vo.setChangePoints(log.getChangePoints());
        vo.setBalanceAfter(log.getBalanceAfter());
        vo.setRefOrderNo(log.getRefOrderNo());
        vo.setRemark(log.getRemark());
        vo.setCreateTime(log.getCreateTime());
        return vo;
    }

    private String resolveChangeTypeText(String changeType) {
        if (CHANGE_TYPE_BONUS.equalsIgnoreCase(changeType)) {
            return "会员赠送";
        }
        return "点数变更";
    }

    private long safePage(Long value, long fallback) {
        if (value == null || value < 1L) {
            return fallback;
        }
        return value;
    }

    private long safeSize(Long value, long fallback) {
        if (value == null || value < 1L) {
            return fallback;
        }
        return value;
    }
}

