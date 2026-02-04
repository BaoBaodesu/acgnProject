package com.acgn.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class IdParseUtils {

    private IdParseUtils() {}

    public static Long toLong(String id) {
        if (id == null) {
            return null;
        }
        String s = id.trim();
        if (s.isEmpty()) {
            return null;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                throw new IllegalArgumentException("ID 非法: " + id);
            }
        }
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ID 超出范围: " + id);
        }
    }

    public static List<Long> toLongList(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> res = new ArrayList<>();
        for (String id : ids) {
            Long v = toLong(id);
            if (v != null) {
                res.add(v);
            }
        }
        return res;
    }
}
