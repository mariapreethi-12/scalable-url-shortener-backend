package com.demo.urlservice.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ShortCodeGeneratorTest {

    private final ShortCodeGenerator generator = new ShortCodeGenerator();

    @Test
    void generatesBase62CodeWithExpectedLength() {
        String code = generator.generate(7);

        assertThat(code).hasSize(7);
        assertThat(code).matches("[0-9A-Za-z]{7}");
    }

    @Test
    void generatesDifferentCodesAcrossCalls() {
        assertThat(generator.generate()).isNotEqualTo(generator.generate());
    }
}
