package com.acgn.mapper;

import com.acgn.entity.VipPlan;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface VipPlanMapper extends BaseMapper<VipPlan> {

    @Select("SELECT * FROM vip_plan WHERE status = 1")
    List<VipPlan> selectEnabled();

    @Select("SELECT * FROM vip_plan WHERE id = #{id}")
    VipPlan selectById(@Param("id") Long id);
}
