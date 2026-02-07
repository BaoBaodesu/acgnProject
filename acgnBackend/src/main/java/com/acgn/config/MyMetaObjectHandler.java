package com.acgn.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * MyBatis-Plus 自动填充处理器
 * 统一处理所有时间字段的自动填充
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        // 原有字段
        fillInsertIfAbsent(metaObject, "createTime");
        fillInsertIfAbsent(metaObject, "updateTime");
        fillInsertIfAbsent(metaObject, "uploadTime");
        fillInsertIfAbsent(metaObject, "lastLoginTime");

        // 新增字段（用于首页管理模块）
        fillInsertIfAbsent(metaObject, "createdAt");
        fillInsertIfAbsent(metaObject, "updatedAt");
        fillInsertIfAbsent(metaObject, "publishedAt");
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // 原有字段
        fillUpdate(metaObject, "updateTime");
        fillUpdate(metaObject, "lastLoginTime");

        // 新增字段（用于首页管理模块）
        fillUpdate(metaObject, "updatedAt");
    }

    /**
     * 插入时填充（仅当字段存在且当前值为null时才填充）
     */
    private void fillInsertIfAbsent(MetaObject metaObject, String fieldName) {
        // 检查字段是否存在
        if (!metaObject.hasGetter(fieldName)) {
            return;
        }

        // 检查当前值是否为null
        Object current = this.getFieldValByName(fieldName, metaObject);
        if (current != null) {
            return;
        }

        // 根据字段类型填充
        Class<?> type = metaObject.getGetterType(fieldName);
        if (LocalDateTime.class.equals(type)) {
            this.strictInsertFill(metaObject, fieldName, LocalDateTime.class, LocalDateTime.now());
        } else if (Date.class.equals(type)) {
            this.strictInsertFill(metaObject, fieldName, Date.class, new Date());
        }
    }

    /**
     * 更新时填充
     */
    private void fillUpdate(MetaObject metaObject, String fieldName) {
        // 检查字段是否存在
        if (!metaObject.hasGetter(fieldName)) {
            return;
        }

        // 根据字段类型填充
        Class<?> type = metaObject.getGetterType(fieldName);
        if (LocalDateTime.class.equals(type)) {
            this.strictUpdateFill(metaObject, fieldName, LocalDateTime.class, LocalDateTime.now());
        } else if (Date.class.equals(type)) {
            this.strictUpdateFill(metaObject, fieldName, Date.class, new Date());
        }
    }
}