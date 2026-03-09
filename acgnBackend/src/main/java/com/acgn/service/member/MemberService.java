package com.acgn.service.member;

import com.acgn.dto.member.VipPlanSaveDTO;
import com.acgn.vo.member.MemberMeVO;
import com.acgn.vo.member.MemberPrivilegeConfigVO;
import com.acgn.vo.member.PaymentChannelConfigVO;
import com.acgn.vo.member.VipPlanVO;
import java.util.List;

public interface MemberService {

    MemberMeVO getMemberMe(Long userId);

    MemberPrivilegeConfigVO getMemberPrivilegeConfig();

    PaymentChannelConfigVO getPaymentChannelConfig();

    List<VipPlanVO> listActivePlans();

    List<VipPlanVO> listAllPlans();

    Long createPlan(VipPlanSaveDTO dto);

    void updatePlan(Long id, VipPlanSaveDTO dto);

    void updatePlanStatus(Long id, Integer status);
}
