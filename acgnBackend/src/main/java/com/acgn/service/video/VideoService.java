// service/video/VideoService.java
package com.acgn.service.video;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.acgn.entity.Video;

public interface VideoService extends IService<Video> {
    Long createWithContent(Video v, String title, String coverUrl, Integer status, String region);
    boolean updateWithContent(Video v, String title, String coverUrl, Integer status, String region);
    Page<Video> pageQuery(Page<Video> page, String keyword, Integer status, Integer sourceType);
    boolean removeAll(Long id);
}
