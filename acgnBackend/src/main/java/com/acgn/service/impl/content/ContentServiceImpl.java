// service/impl/ContentServiceImpl.java
package com.acgn.service.impl.content;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.acgn.entity.Content;
import com.acgn.mapper.ContentMapper;
import com.acgn.service.content.ContentService;
import org.springframework.stereotype.Service;

@Service
public class ContentServiceImpl extends ServiceImpl<ContentMapper, Content> implements ContentService {

}
