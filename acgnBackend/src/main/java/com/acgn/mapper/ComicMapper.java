package com.acgn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.acgn.entity.Comic;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ComicMapper extends BaseMapper<Comic> {}