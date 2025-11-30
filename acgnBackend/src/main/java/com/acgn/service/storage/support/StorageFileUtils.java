package com.acgn.service.storage.support;

import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public final class StorageFileUtils {

    private static final Pattern INVALID_FILENAME_CHARS = Pattern.compile("[\\\\/:*?\"<>|]+");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");

    private StorageFileUtils() {
    }

    public static String getExt(String name) {
        if (name == null) return "";
        int i = name.lastIndexOf('.');
        return i >= 0 ? name.substring(i + 1).toLowerCase(Locale.ROOT) : "";
    }

    public static String guessQualityByName(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (n.contains("2160") || n.contains("4k")) return "4K";
        if (n.contains("1440") || n.contains("2k")) return "1440P";
        if (n.contains("1080")) return "1080P";
        if (n.contains("720"))  return "720P";
        if (n.contains("480"))  return "480P";
        return "DEFAULT";
    }

    public static String sanitizeForFileName(String value, String defaultValue) {
        String text = StringUtils.hasText(value) ? value : defaultValue;
        text = INVALID_FILENAME_CHARS.matcher(text).replaceAll("_");
        text = WHITESPACE_PATTERN.matcher(text).replaceAll("_");
        return text;
    }

    public static int compareNatural(String left, String right) {
        if (Objects.equals(left, right)) {
            return 0;
        }
        int i = 0;
        int j = 0;
        int n = left.length();
        int m = right.length();
        while (i < n && j < m) {
            char c1 = left.charAt(i);
            char c2 = right.charAt(j);
            if (Character.isDigit(c1) && Character.isDigit(c2)) {
                int startI = i;
                int startJ = j;
                while (i < n && Character.isDigit(left.charAt(i))) {
                    i++;
                }
                while (j < m && Character.isDigit(right.charAt(j))) {
                    j++;
                }
                String num1 = left.substring(startI, i);
                String num2 = right.substring(startJ, j);
                String trimmed1 = num1.replaceFirst("^0+", "");
                String trimmed2 = num2.replaceFirst("^0+", "");
                if (trimmed1.isEmpty()) {
                    trimmed1 = "0";
                }
                if (trimmed2.isEmpty()) {
                    trimmed2 = "0";
                }
                if (trimmed1.length() != trimmed2.length()) {
                    return trimmed1.length() - trimmed2.length();
                }
                int cmp = trimmed1.compareTo(trimmed2);
                if (cmp != 0) {
                    return cmp;
                }
                cmp = num1.length() - num2.length();
                if (cmp != 0) {
                    return cmp;
                }
                continue;
            }
            int cmp = Character.compare(Character.toLowerCase(c1), Character.toLowerCase(c2));
            if (cmp != 0) {
                return cmp;
            }
            i++;
            j++;
        }
        if (i == n && j == m) {
            return 0;
        }
        if (i == n) {
            return -1;
        }
        if (j == m) {
            return 1;
        }
        return left.substring(i).compareToIgnoreCase(right.substring(j));
    }
}
