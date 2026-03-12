package com.acgn.service.content;

import com.acgn.common.ContentType;
import com.baomidou.mybatisplus.extension.service.IService;
import com.acgn.entity.Content;

import java.util.Optional;

public interface ContentService extends IService<Content> {

    Optional<Content> findByIdIfType(Long id, ContentType... allowedTypes);

    default boolean isTypeIn(Long id, ContentType... allowedTypes) {
        return findByIdIfType(id, allowedTypes).isPresent();
    }


    boolean removeByIdForce(Long id);

    boolean markDeletedById(Long id);

    boolean restoreById(Long id, Integer status);
}
