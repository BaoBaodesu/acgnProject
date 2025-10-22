// src/main/java/com/acgn/service/impl/video/VideoMediaServiceImpl.java
package com.acgn.service.impl.video;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.entity.VideoMedia;
import com.acgn.mapper.VideoMediaMapper;
import com.acgn.service.video.VideoMediaService;
import org.springframework.stereotype.Service;

@Service
public class VideoMediaServiceImpl extends ServiceImpl<VideoMediaMapper, VideoMedia> implements VideoMediaService {}
