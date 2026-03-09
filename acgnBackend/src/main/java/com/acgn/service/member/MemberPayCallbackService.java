package com.acgn.service.member;

import com.acgn.vo.member.MemberPayReturnVO;
import java.util.Map;

public interface MemberPayCallbackService {

    String handleAlipayNotify(Map<String, String> params);

    MemberPayReturnVO parseReturnParams(Map<String, String> params);

    void repairOrderIfPaid(String orderNo);
}

