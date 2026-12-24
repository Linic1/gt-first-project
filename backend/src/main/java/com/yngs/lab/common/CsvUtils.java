package com.yngs.lab.common;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * CSV 导出工具：带 UTF-8 BOM，Excel 直接打开中文不乱码。
 * 选用 CSV 而非 Excel 库，避免引入额外依赖；字段含逗号/引号/换行时按 RFC4180 转义。
 */
public final class CsvUtils {

    private CsvUtils() { }

    public static String escape(Object value) {
        if (value == null) return "";
        String s = String.valueOf(value);
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    public static byte[] toCsvBytes(List<String> header, List<List<Object>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM
        appendRow(sb, header.stream().map(h -> (Object) h).toList());
        for (List<Object> row : rows) {
            appendRow(sb, row);
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendRow(StringBuilder sb, List<Object> row) {
        for (int i = 0; i < row.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(row.get(i)));
        }
        sb.append("\r\n");
    }
}
