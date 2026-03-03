package com.acgn.service.portal;

import com.acgn.dto.LatestUpdateItemDTO;
import com.acgn.dto.PageResult;
import java.util.List;

/**
 * 最近更新服务：聚合番剧、漫画、小说的最新集/章，按更新时间排序。
 */
public interface LatestUpdateService {

    /**
     * 获取最近更新列表（首页用，取前 limit 条）
     */
    List<LatestUpdateItemDTO> listForHome(int limit);

    /**
     * 分页获取最近更新列表（/portal/latest 用）
     */
    PageResult<LatestUpdateItemDTO> page(int page, int pageSize);
}
