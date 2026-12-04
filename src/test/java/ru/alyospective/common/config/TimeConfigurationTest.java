package ru.alyospective.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class TimeConfigurationTest {

    @Test
    void clockUsesUtc() {
        var clock = new TimeConfiguration().clock();
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
    }
}
