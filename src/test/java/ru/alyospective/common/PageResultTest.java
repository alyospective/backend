package ru.alyospective.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ru.alyospective.common.pagination.PageResult;

class PageResultTest {

    @Test
    void keepsAllValues() {
        var result = new PageResult<>(List.of("a", "b"), 1, 2, 5, 3);

        assertThat(result.items()).containsExactly("a", "b");
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalItems()).isEqualTo(5);
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    void supportsEmptyPage() {
        var result = new PageResult<String>(List.of(), 0, 20, 0, 0);

        assertThat(result.items()).isEmpty();
        assertThat(result.totalItems()).isZero();
        assertThat(result.totalPages()).isZero();
    }
}
