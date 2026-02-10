package com.acgn.mapper;

import java.util.List;
import java.util.Map;

public class NovelChapterSqlProvider {

    public String deletePhysicalByIds(Map<String, Object> params) {
        Object value = params.get("chapterIds");
        if (!(value instanceof List) || ((List<?>) value).isEmpty()) {
            return "DELETE FROM novel_chapter WHERE 1 = 0";
        }
        List<?> ids = (List<?>) value;
        StringBuilder sb = new StringBuilder("DELETE FROM novel_chapter WHERE id IN (");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append("#{chapterIds[").append(i).append("]}");
        }
        sb.append(')');
        return sb.toString();
    }
}
