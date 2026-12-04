package ru.alyospective.common.util;

import java.text.Normalizer;
import java.util.Locale;

public final class StringNormalizer {
    private StringNormalizer() {}

    public static String normalize(String value) {
        if (value == null) {
            return null;
        }
        return Normalizer.normalize(value.trim(), Normalizer.Form.NFC);
    }

    public static String normalizeEmail(String email) {
        String normalized = normalize(email);
        return normalized == null ? null : normalized.toLowerCase(Locale.ROOT);
    }
}
