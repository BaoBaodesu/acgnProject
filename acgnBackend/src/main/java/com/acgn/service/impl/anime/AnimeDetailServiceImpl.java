// src/main/java/com/acgn/service/impl/anime/AnimeDetailServiceImpl.java
package com.acgn.service.impl.anime;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.entity.AnimeDetail;
import com.acgn.mapper.AnimeDetailMapper;
import com.acgn.service.anime.AnimeDetailService;
import org.springframework.stereotype.Service;

@Service
public class AnimeDetailServiceImpl extends ServiceImpl<AnimeDetailMapper, AnimeDetail> implements AnimeDetailService {}
