package ru.alyospective.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import ru.alyospective.common.util.UuidV7Generator;

class UuidV7GeneratorTest {

    private final UuidV7Generator generator = new UuidV7Generator();

    @Test
    void hasCorrectVersionAndVariant() {
        UUID id = generator.generate();
        assertThat(id.version()).isEqualTo(7);
        assertThat(id.variant()).isEqualTo(2);
    }

    @Test
    void containsCurrentTimestamp() {
        long before = System.currentTimeMillis();
        UUID id = generator.generate();
        long after = System.currentTimeMillis();
        long timestamp = id.getMostSignificantBits() >>> 16;
        assertThat(timestamp).isBetween(before - 100, after + 100);
    }

    @Test
    void isMonotonic() {
        UUID previous = generator.generate();
        for (int i = 0; i < 10_000; i++) {
            UUID next = generator.generate();
            assertThat(next.toString()).isGreaterThan(previous.toString());
            previous = next;
        }
    }

    @Test
    void generatesUniqueIdsConcurrently() {
        var ids =
                IntStream.range(0, 10_000).parallel().mapToObj(i -> generator.generate()).toList();
        assertThat(ids).doesNotHaveDuplicates();
    }
}
