package com.ilgarscode.edurank.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StudentServiceTest {

    @Test
    void finIsMaskedExceptFirstTwoAndLastCharacter() {
        assertThat(StudentService.maskFin("AB12CD3")).isEqualTo("AB****3");
        assertThat(StudentService.maskFin("ABC")).isEqualTo("***");
        assertThat(StudentService.maskFin(null)).isEqualTo("***");
    }
}
