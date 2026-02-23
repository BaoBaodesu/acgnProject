package com.acgn.mapper;

import com.acgn.entity.UserTagPreference;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface UserTagPreferenceMapper extends BaseMapper<UserTagPreference> {

    List<UserTagPreference> selectByUserAndType(@Param("userId") Long userId,
                                                @Param("contentType") String contentType);

    int batchReplace(@Param("list") List<UserTagPreference> list);

    int deleteByUserAndType(@Param("userId") Long userId,
                            @Param("contentType") String contentType);
}
