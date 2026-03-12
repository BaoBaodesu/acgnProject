// service/impl/ContentServiceImpl.java
package com.acgn.service.impl.content;

import com.acgn.common.ContentType;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import com.acgn.entity.Content;
import com.acgn.mapper.ContentMapper;
import com.acgn.service.content.ContentService;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ContentServiceImpl extends ServiceImpl<ContentMapper, Content> implements ContentService {

    @Override
    public Optional<Content> findByIdIfType(Long id, ContentType... allowedTypes) {
        if (id == null || allowedTypes == null || allowedTypes.length == 0) {
            return Optional.empty();
        }

        List<Integer> codes = Arrays.stream(allowedTypes)
                .filter(Objects::nonNull)
                .map(ContentType::getCode)
                .collect(Collectors.toList());
        if (codes.isEmpty()) {
            return Optional.empty();
        }

        Content content = this.lambdaQuery()
                .eq(Content::getId, id)
                .in(Content::getContentType, codes)
                .one();
        return Optional.ofNullable(content);
    }

    @Override
    public boolean removeByIdForce(Long id) {
        if (id == null) {
            return false;
        }
        return SqlHelper.retBool(this.getBaseMapper().deletePhysicalById(id));
    }

    @Override
    public boolean markDeletedById(Long id) {
        if (id == null) {
            return false;
        }
        return SqlHelper.retBool(this.getBaseMapper().markDeletedById(id));
    }

    @Override
    public boolean restoreById(Long id, Integer status) {
        if (id == null) {
            return false;
        }
        int restoreStatus = status == null ? 1 : status;
        return SqlHelper.retBool(this.getBaseMapper().restoreById(id, restoreStatus));
    }
}
