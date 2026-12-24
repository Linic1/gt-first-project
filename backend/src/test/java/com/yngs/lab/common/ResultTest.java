package com.yngs.lab.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ResultTest {

    @Test
    void okWrapsData() {
        Result<String> result = Result.ok("hello");
        assertEquals(0, result.getCode());
        assertEquals("hello", result.getData());
    }

    @Test
    void failHasNoData() {
        Result<Void> result = Result.fail(501, "not implemented");
        assertEquals(501, result.getCode());
        assertNull(result.getData());
    }
}
