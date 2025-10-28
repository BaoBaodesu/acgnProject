// service/impl/ContentServiceImpl.java
package com.acgn.service.impl.content;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import com.acgn.entity.Content;
import com.acgn.mapper.ContentMapper;
import com.acgn.service.content.ContentService;
import org.springframework.stereotype.Service;

@Service
public class ContentServiceImpl extends ServiceImpl<ContentMapper, Content> implements ContentService {

    @Override
    public boolean removeByIdForce(Long id) {
        if (id == null) {
            return false;
        }
        return SqlHelper.retBool(this.getBaseMapper().deletePhysicalById(id));
    }
}
