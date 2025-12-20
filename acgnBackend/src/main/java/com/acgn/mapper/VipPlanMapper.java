package com.acgn.mapper;

import com.acgn.entity.VipPlan;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface VipPlanMapper extends BaseMapper<VipPlan> {

    @Select("SELECT * FROM vip_plan WHERE status = 1")
    List<VipPlan> selectEnabled();
}
