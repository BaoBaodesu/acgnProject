package com.acgn.mapper;

import com.acgn.entity.PayOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PayOrderMapper extends BaseMapper<PayOrder> {

    @Update("UPDATE pay_order SET pay_status = #{status}, alipay_trade_no = #{alipayTradeNo}, pay_time = NOW() WHERE order_no = #{orderNo}")
    int updatePayStatus(@Param("orderNo") String orderNo,
                        @Param("status") int status,
                        @Param("alipayTradeNo") String alipayTradeNo);

    @Select("SELECT * FROM pay_order WHERE order_no = #{orderNo} LIMIT 1")
    PayOrder selectByOrderNo(@Param("orderNo") String orderNo);

    @Select("<script>" +
            "SELECT * FROM pay_order " +
            "<where>" +
            " <if test='bizType!=null and bizType!=\"\"'> AND biz_type = #{bizType} </if>" +
            " <if test='payStatus!=null'> AND pay_status = #{payStatus} </if>" +
            "</where>" +
            "ORDER BY create_time DESC" +
            "</script>")
    IPage<PayOrder> pageOrders(Page<PayOrder> page,
                               @Param("bizType") String bizType,
                               @Param("payStatus") Integer payStatus);
}
