package ru.alyospective;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

public class ModularityTest {
    private final ApplicationModules modules = ApplicationModules.of(AlyospectiveApplication.class);

    @Test
    void verifyModularStructure() {
        modules.forEach(System.out::println);

        modules.verify();
    }
}
