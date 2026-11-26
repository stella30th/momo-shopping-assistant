package com.momoassistant.inventory.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NameNormalizerTest {

    @Test
    void stripsVietnameseDiacriticsAndPunctuation() {
        assertEquals("dau goi clear 650ml", NameNormalizer.normalize("  Dầu gội CLEAR - 650ml "));
        assertEquals("sua rua mat cerave", NameNormalizer.normalize("Sữa rửa mặt (CeraVe)"));
        assertEquals("do an", NameNormalizer.normalize("Đồ ăn"));
    }

    @Test
    void handlesNull() {
        assertEquals("", NameNormalizer.normalize(null));
    }
}
