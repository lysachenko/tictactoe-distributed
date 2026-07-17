package com.lysachenko.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SymbolTest {

    @Test
    void codeMatchesEnumName() {
        assertThat(Symbol.X.getCode()).isEqualTo('X');
        assertThat(Symbol.O.getCode()).isEqualTo('O');
    }

    @Test
    void oppositeTogglesBetweenXAndO() {
        assertThat(Symbol.opposite(Symbol.X)).isEqualTo(Symbol.O);
        assertThat(Symbol.opposite(Symbol.O)).isEqualTo(Symbol.X);
    }
}
