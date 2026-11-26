package com.momoassistant.inventory.domain;

import java.text.Normalizer;
import java.util.Locale;

/** Normalizes product names so repeat purchases match: lowercase, no diacritics, single spaces. */
public final class NameNormalizer {

    private NameNormalizer() {}

    public static String normalize(String name) {
        if (name == null) {
            return "";
        }
        String s = name.trim().toLowerCase(Locale.ROOT).replace('đ', 'd');
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        s = s.replaceAll("[^a-z0-9]+", " ").trim();
        return s;
    }
}
