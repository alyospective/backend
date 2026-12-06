package ru.alyospective.user.model;

import ru.alyospective.common.util.StringNormalizer;

final class Fields {

    private Fields() {}

    static String optional(String value, int maxLength, String name) {
        String normalized = StringNormalizer.normalize(value);
        if (normalized == null || normalized.isEmpty()) {
            return null;
        }
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    name + " must not exceed " + maxLength + " characters");
        }
        return normalized;
    }
}
