package com.acgn.service.content;


import com.baomidou.mybatisplus.extension.service.IService;
import com.acgn.entity.Content;

public interface ContentService extends IService<Content> {

    boolean removeByIdForce(Long id);
}