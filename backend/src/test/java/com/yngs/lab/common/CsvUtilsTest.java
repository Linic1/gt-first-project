package com.yngs.lab.common;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CSV 导出工具测试：BOM + 特殊字符转义。 */
class CsvUtilsTest {

    @Test
    void escapeSpecialCharacters() {
        assertEquals("plain", CsvUtils.escape("plain"));
        assertEquals("", CsvUtils.escape(null));
        assertEquals("\"a,b\"", CsvUtils.escape("a,b"));
        assertEquals("\"a\"\"b\"", CsvUtils.escape("a\"b"));
    }

    @Test
    void csvHasUtf8BomAndHeader() {
        byte[] bytes = CsvUtils.toCsvBytes(List.of("名称", "数量"),
                List.of(List.of("示波器", 3)));
        assertEquals((byte) 0xEF, bytes[0]);
        assertEquals((byte) 0xBB, bytes[1]);
        assertEquals((byte) 0xBF, bytes[2]);
        String text = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(text.contains("名称,数量"));
        assertTrue(text.contains("示波器,3"));
    }
}
