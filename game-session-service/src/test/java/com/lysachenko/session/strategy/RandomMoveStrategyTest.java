package com.lysachenko.session.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lysachenko.common.Symbol;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class RandomMoveStrategyTest {

  private final RandomMoveStrategy strategy = new RandomMoveStrategy();

  @RepeatedTest(20)
  void alwaysReturnsAnEmptyCellIndex() {
    String board = "XO_X_O_X_";

    int move = strategy.chooseMove(board, Symbol.O);

    assertThat(board.charAt(move)).isEqualTo('_');
  }

  @Test
  void returnsTheOnlyEmptyCellWhenJustOneLeft() {
    String board = "XOXOXOXO_";

    int move = strategy.chooseMove(board, Symbol.X);

    assertThat(move).isEqualTo(8);
  }

  @Test
  void throwsWhenBoardFull() {
    assertThatThrownBy(() -> strategy.chooseMove("XOXOXOXOX", Symbol.X))
        .isInstanceOf(IllegalStateException.class);
  }
}
