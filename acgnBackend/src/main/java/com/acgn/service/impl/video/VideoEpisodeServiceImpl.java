// src/main/java/com/acgn/service/impl/video/VideoEpisodeServiceImpl.java
package com.acgn.service.impl.video;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.entity.VideoEpisode;
import com.acgn.mapper.VideoEpisodeMapper;
import com.acgn.service.video.VideoEpisodeService;
import org.springframework.stereotype.Service;

@Service
public class VideoEpisodeServiceImpl extends ServiceImpl<VideoEpisodeMapper, VideoEpisode> implements VideoEpisodeService {}
