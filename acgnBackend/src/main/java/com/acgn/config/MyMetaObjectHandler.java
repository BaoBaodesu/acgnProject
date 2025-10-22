package com.acgn.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * MyBatis-Plus 自动填充处理器
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        // 只对声明了 fill 的字段生效
        fillInsertIfAbsent(metaObject, "createTime");
        fillInsertIfAbsent(metaObject, "updateTime");
        fillInsertIfAbsent(metaObject, "uploadTime");
        fillInsertIfAbsent(metaObject, "lastLoginTime");
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        fillUpdate(metaObject, "updateTime");
        fillUpdate(metaObject, "lastLoginTime"); // 若有业务需要
    }

    private void fillInsertIfAbsent(MetaObject metaObject, String fieldName) {
        if (!metaObject.hasGetter(fieldName)) return;
        Object current = this.getFieldValByName(fieldName, metaObject);
        if (current != null) return;

        Class<?> type = metaObject.getGetterType(fieldName);
        if (LocalDateTime.class.equals(type)) {
            this.strictInsertFill(metaObject, fieldName, LocalDateTime.class, LocalDateTime.now());
        } else if (Date.class.equals(type)) {
            this.strictInsertFill(metaObject, fieldName, Date.class, new Date());
        }
    }

    private void fillUpdate(MetaObject metaObject, String fieldName) {
        if (!metaObject.hasGetter(fieldName)) return;

        Class<?> type = metaObject.getGetterType(fieldName);
        if (LocalDateTime.class.equals(type)) {
            this.strictUpdateFill(metaObject, fieldName, LocalDateTime.class, LocalDateTime.now());
        } else if (Date.class.equals(type)) {
            this.strictUpdateFill(metaObject, fieldName, Date.class, new Date());
        }
    }
}
