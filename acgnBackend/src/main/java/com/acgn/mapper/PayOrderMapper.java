package com.acgn.mapper;

import com.acgn.entity.PayOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PayOrderMapper extends BaseMapper<PayOrder> {

    @Select("SELECT * FROM pay_order WHERE order_no = #{orderNo} LIMIT 1")
    PayOrder selectByOrderNo(@Param("orderNo") String orderNo);

    @Update("UPDATE pay_order SET pay_status = #{status}, alipay_trade_no = #{tradeNo}, notify_time = NOW() WHERE id = #{id} AND pay_status = 0")
    int markPaid(@Param("id") Long id, @Param("status") int status, @Param("tradeNo") String tradeNo);
}
