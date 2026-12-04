package ru.alyospective.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.alyospective.common.pagination.PageQuery;

class PageQueryTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 50, PageQuery.MAX_SIZE})
    void acceptsValidSizes(int size) {
        var query = new PageQuery(0, size);

        assertThat(query.page()).isZero();
        assertThat(query.size()).isEqualTo(size);
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, PageQuery.MAX_SIZE + 1})
    void rejectsInvalidSizes(int size) {
        assertThatThrownBy(() -> new PageQuery(0, size))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNegativePage() {
        assertThatThrownBy(() -> new PageQuery(-1, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void maxSizeIsOneHundred() {
        assertThat(PageQuery.MAX_SIZE).isEqualTo(100);
    }
}
