package com.example.programmingcontests.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UrlTokenGeneratorTest {
    private final UrlTokenGenerator generator = new UrlTokenGenerator();

    @Test
    void 作るたびに違う43文字のURLで使えるトークンになる() {
        String first = generator.generate();

        // 32バイトの乱数を、URL で使える文字だけの base64 にした長さ
        assertTrue(first.matches("[A-Za-z0-9_-]{43}"), first);
        assertNotEquals(first, generator.generate());
    }

    @Test
    void ハッシュはSHA256の16進数になる() {
        // SHA-256 の公開されている例（"abc"）
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", generator.hash("abc"));
    }
}
