package ru.alyospective.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import ru.alyospective.common.config.TimeConfiguration;

class TimeConfigurationTest {

    @Test
    void clockUsesUtc() {
        var clock = new TimeConfiguration().clock();
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
    }
}
