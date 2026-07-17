package com.lysachenko.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BoardTest {

    @Test
    void winningLinesCoverEightLinesOfThreeCellsEach() {
        assertThat(Board.WINNING_LINES.length).isEqualTo(8);
        for (int[] line : Board.WINNING_LINES) {
            assertThat(line).hasSize(3);
            for (int cell : line) {
                assertThat(cell).isBetween(0, Board.SIZE - 1);
            }
        }
    }

    @Test
    void winningLinesAreAllDistinct() {
        Set<String> seen = new HashSet<>();
        for (int[] line : Board.WINNING_LINES) {
            assertThat(seen.add(line[0] + "-" + line[1] + "-" + line[2])).isTrue();
        }
    }
}
