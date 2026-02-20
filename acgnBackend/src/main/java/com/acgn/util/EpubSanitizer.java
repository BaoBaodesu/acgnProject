package com.acgn.util;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 野生 EPUB 文件预清洗工具
 * 处理 BOM、编码探测、OPF 常见畸形问题
 */
public final class EpubSanitizer {

    private EpubSanitizer() {
    }

    /**
     * 从 EPUB(ZIP) 中读取指定条目，自动处理编码和 BOM
     */
    public static String readEntry(ZipFile zip, String entryName) throws IOException {
        ZipEntry entry = zip.getEntry(entryName);
        if (entry == null) {
            throw new FileNotFoundException("EPUB 中找不到: " + entryName);
        }

        byte[] raw;
        try (InputStream is = zip.getInputStream(entry);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int len;
            while ((len = is.read(buf)) != -1) {
                bos.write(buf, 0, len);
            }
            raw = bos.toByteArray();
        }

        String content = decodeBytes(raw);

        // 去 BOM
        if (content.length() > 0 && content.charAt(0) == '\uFEFF') {
            content = content.substring(1);
        }

        return content;
    }

    /**
     * 读取 OPF 并做畸形修复，返回可被标准 XML 解析器处理的字符串
     */
    public static String readAndFixOpf(ZipFile zip, String opfPath) throws IOException {
        String content = readEntry(zip, opfPath);
        return fixCommonOpfIssues(content);
    }

    /**
     * Read XML-like files from disk with BOM and charset handling.
     */
    public static String readFile(Path path) throws IOException {
        return decodeBytes(Files.readAllBytes(path));
    }

    /**
     * Decode raw text bytes with BOM/charset auto-detection.
     */
    public static String decodeText(byte[] raw) {
        return decodeBytes(raw);
    }

    /**
     * 修复野生 OPF 中的常见问题
     */
    public static String fixCommonOpfIssues(String opf) {
        // 修复 1：mlns -> xmlns（epubBuilder 等工具的常见 typo）
        opf = opf.replace(" mlns=", " xmlns=");

        // 修复 2：确保 XML 声明中 encoding 为 UTF-8（转码后内容已是 UTF-8，声明必须一致）
        opf = opf.replaceFirst("encoding=[\"'][^\"']+[\"']", "encoding=\"UTF-8\"");

        // 修复 3：统一换行符为 LF
        opf = opf.replace("\r\n", "\n").replace("\r", "\n");

        // 修复 4：如果 <package> 缺少 xmlns，补上 OPF 默认命名空间
        if (opf.contains("<package") && !opf.contains("xmlns=\"http://www.idpf.org/2007/opf\"")) {
            opf = opf.replaceFirst("<package([^>]*?)>", "<package$1 xmlns=\"http://www.idpf.org/2007/opf\">");
        }

        return opf;
    }

    /**
     * 编码探测：BOM 优先 -> UTF-8 严格解码 -> GBK -> ISO-8859-1 兜底
     */
    private static String decodeBytes(byte[] raw) {
        // 有 UTF-8 BOM 直接走 UTF-8
        if (raw.length >= 3
                && (raw[0] & 0xFF) == 0xEF
                && (raw[1] & 0xFF) == 0xBB
                && (raw[2] & 0xFF) == 0xBF) {
            return new String(raw, StandardCharsets.UTF_8);
        }

        // 尝试 UTF-8 严格解码（遇到非法字节立即失败）
        try {
            CharBuffer cb = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(raw));
            return cb.toString();
        } catch (Exception ignored) {
        }

        // GBK（中文 EPUB 高频非 UTF-8 编码）
        try {
            return new String(raw, Charset.forName("GBK"));
        } catch (Exception ignored) {
        }

        // 兜底：ISO-8859-1，1:1 映射永远不会抛异常
        return new String(raw, StandardCharsets.ISO_8859_1);
    }
}
