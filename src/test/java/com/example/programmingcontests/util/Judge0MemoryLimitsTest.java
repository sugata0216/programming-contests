package com.example.programmingcontests.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Judge0MemoryLimitsTest {
    @Test
    void 言語に合わせて上限を選ぶ() {
        Judge0MemoryLimits limits = new Judge0MemoryLimits(1, 2, 3);

        assertEquals(2, limits.limitFor("Java"));
        assertEquals(3, limits.limitFor("JavaScript"));
        assertEquals(1, limits.limitFor("Python"));
    }
}
