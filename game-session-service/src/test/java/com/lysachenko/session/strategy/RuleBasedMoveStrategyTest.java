package com.lysachenko.session.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lysachenko.common.Symbol;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RuleBasedMoveStrategyTest {

  private final RuleBasedMoveStrategy strategy = new RuleBasedMoveStrategy();

  @ParameterizedTest(name = "board=\"{0}\", symbol={1} -> move {2}")
  @CsvSource({
      "XX_______, X, 2", // X X _  -> X should complete the top row at index 2
      "OO_______, X, 2", // O O _  -> X has no win, must block at index 2
      "_________, X, 4"  // empty board -> center is the strongest opening
  })
  void choosesExpectedMove(String board, Symbol symbol, int expectedMove) {
    int move = strategy.chooseMove(board, symbol);

    assertThat(move).isEqualTo(expectedMove);
  }

  @Test
  void picksCornerWhenCenterTaken() {
    String board = "____X____";

    int move = strategy.chooseMove(board, Symbol.O);

    assertThat(move).isIn(0, 2, 6, 8);
  }

  @Test
  void throwsWhenBoardFull() {
    String fullBoard = "XOXOXOXOX";

    assertThatThrownBy(() -> strategy.chooseMove(fullBoard, Symbol.X))
        .isInstanceOf(IllegalStateException.class);
  }
}
