package com.acgn.service.member;

import com.acgn.dto.member.MemberPointsLogQueryDTO;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.member.MemberPointsLogItemVO;

public interface MemberPointsService {

    PageResponse<MemberPointsLogItemVO> pageMyPointsLogs(Long userId, MemberPointsLogQueryDTO queryDTO);
}
