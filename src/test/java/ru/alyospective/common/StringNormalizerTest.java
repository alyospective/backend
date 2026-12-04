package ru.alyospective.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.alyospective.common.util.StringNormalizer;

class StringNormalizerTest {

    @Test
    void normalizeTrimsAndKeepsCase() {
        assertThat(StringNormalizer.normalize(" \t Hello World \n")).isEqualTo("Hello World");
    }

    @Test
    void normalizeAppliesNfc() {
        assertThat(StringNormalizer.normalize("Cafe\u0301")).isEqualTo("Caf\u00e9");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\t\n"})
    void normalizeTurnsBlankIntoEmptyString(String value) {
        assertThat(StringNormalizer.normalize(value)).isEmpty();
    }

    @Test
    void normalizeKeepsNull() {
        assertThat(StringNormalizer.normalize(null)).isNull();
    }

    @Test
    void normalizeEmailTrimsAndLowercases() {
        assertThat(StringNormalizer.normalizeEmail("  TEST@Mail.COM ")).isEqualTo("test@mail.com");
    }

    @Test
    void normalizeEmailAppliesNfc() {
        assertThat(StringNormalizer.normalizeEmail("CAFE\u0301@mail.com"))
                .isEqualTo("caf\u00e9@mail.com");
    }

    @Test
    void normalizeEmailDoesNotDependOnSystemLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));

            assertThat(StringNormalizer.normalizeEmail("ADMIN@MAIL.COM"))
                    .isEqualTo("admin@mail.com");
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void normalizeEmailKeepsNull() {
        assertThat(StringNormalizer.normalizeEmail(null)).isNull();
    }
}
