package com.acgn.service.novel;

import com.acgn.entity.Novel;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.web.multipart.MultipartFile;

public interface NovelService extends IService<Novel> {

    Long createWithContent(Novel novel, String title, String coverUrl, Integer status);

    boolean updateWithContent(Novel novel, String title, String coverUrl, Integer status);

    Page<Novel> pageQuery(Page<Novel> page, String title, String author, Integer status, String category);

    Page<Novel> pageQuery(Page<Novel> page, String keyword, String title, String author, String category, Integer status, String sort);

    Page<Novel> pageQueryVisible(Page<Novel> page, String keyword, String title, String author, String category, Integer status, String sort);

    /**
     * 可选按标签名称过滤的分页查询，仅返回对前台可见的记录（排除下架）。
     * tags 为逗号分隔的标签名称列表，匹配任意一个即视为命中。
     */
    Page<Novel> pageQueryVisible(Page<Novel> page, String keyword, String title, String author, String category, Integer status, String sort, String tags);

    boolean removeAll(Long id);

    String updateCover(Long novelId, MultipartFile file);

    /**
     * 根据各章节 word_count 汇总更新小说的总字数
     */
    void refreshNovelWordCount(Long novelId);
}
