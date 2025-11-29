package com.acgn.service.storage.support;

public final class StoragePathUtils {

    private StoragePathUtils() {
    }

    public static String normalizeUrl(String accessPrefix, Object... parts) {
        String p = accessPrefix == null ? "/" : accessPrefix.trim();
        if (p.endsWith("/**")) p = p.substring(0, p.length() - 3);
        if (!p.startsWith("/")) p = "/" + p;
        if (!p.endsWith("/")) p = p + "/";
        StringBuilder sb = new StringBuilder(p);
        for (Object part : parts) {
            if (part == null) continue;
            String s = String.valueOf(part);
            if (s.startsWith("/")) s = s.replaceFirst("^/+", "");
            if (s.endsWith("/")) s = s.replaceFirst("/+$", "");
            sb.append(s).append("/");
        }
        if (sb.charAt(sb.length() - 1) == '/') sb.deleteCharAt(sb.length() - 1);
        return sb.toString();
    }

    public static String normalizedAccessPrefix(String accessPrefix) {
        String p = accessPrefix == null ? "/" : accessPrefix.trim();
        if (p.endsWith("/**")) p = p.substring(0, p.length() - 3);
        if (!p.startsWith("/")) p = "/" + p;
        if (!p.endsWith("/")) p = p + "/";
        return p;
    }
}
