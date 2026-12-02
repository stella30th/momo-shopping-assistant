package com.momoassistant.ai;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Spec 6.8: the AI may only describe numbers it was given. Every number in its answer must appear in the facts,
 * otherwise the answer is dropped and a fixed template is used instead.
 */
public final class NumberGuard {

    private static final Pattern NUMBER = Pattern.compile("\\d+(?:[.,]\\d+)*");

    private NumberGuard() {}

    /** True when every number in {@code text} also occurs in {@code facts} (thousand separators ignored). */
    public static boolean onlyKnownNumbers(String text, String facts) {
        Set<String> allowed = new HashSet<>();
        Matcher f = NUMBER.matcher(facts == null ? "" : facts);
        while (f.find()) {
            allowed.add(normalize(f.group().replaceAll("[.,]", "")));
            for (String part : f.group().split("[.,]")) {
                allowed.add(normalize(part));
            }
        }
        Matcher t = NUMBER.matcher(text == null ? "" : text);
        while (t.find()) {
            if (!allowed.contains(normalize(t.group().replaceAll("[.,]", "")))) {
                return false;
            }
        }
        return true;
    }

    private static String normalize(String digits) {
        String t = digits.replaceFirst("^0+(?=\\d)", "");
        return t.isEmpty() ? "0" : t;
    }
}
