package ru.alyospective;

import org.springframework.boot.SpringApplication;

public class TestAlyospectiveApplication {

    public static void main(String[] args) {
        SpringApplication.from(AlyospectiveApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
