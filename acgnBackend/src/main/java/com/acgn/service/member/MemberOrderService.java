package com.acgn.service.member;

import com.acgn.dto.member.MemberOrderCreateDTO;
import com.acgn.dto.member.MemberMyOrderQueryDTO;
import com.acgn.dto.member.AdminPayOrderQueryDTO;
import com.acgn.vo.common.PageResponse;
import com.acgn.vo.member.AdminPayOrderDetailVO;
import com.acgn.vo.member.AdminPayOrderListItemVO;
import com.acgn.vo.member.MemberOrderCreateVO;
import com.acgn.vo.member.MemberOrderDetailVO;
import com.acgn.vo.member.MemberOrderListItemVO;

public interface MemberOrderService {

    MemberOrderCreateVO createOrder(Long userId, MemberOrderCreateDTO dto);

    MemberOrderDetailVO getOrder(Long userId, String orderNo);

    void cancelOrder(Long userId, String orderNo);

    void reportOpenTimeout(Long userId, String orderNo, String reason);

    int autoCloseExpiredOrders();

    PageResponse<MemberOrderListItemVO> pageMyOrders(Long userId, MemberMyOrderQueryDTO queryDTO);

    PageResponse<AdminPayOrderListItemVO> pageAdminOrders(AdminPayOrderQueryDTO queryDTO);

    AdminPayOrderDetailVO getAdminOrder(String orderNo);
}
