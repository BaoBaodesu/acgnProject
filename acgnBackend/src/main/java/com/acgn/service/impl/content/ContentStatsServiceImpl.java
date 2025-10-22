package com.acgn.service.impl.content;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.entity.ContentStats;
import com.acgn.mapper.ContentStatsMapper;
import com.acgn.service.content.ContentStatsService;
import org.springframework.stereotype.Service;

@Service
public class ContentStatsServiceImpl extends ServiceImpl<ContentStatsMapper, ContentStats> implements ContentStatsService {}
