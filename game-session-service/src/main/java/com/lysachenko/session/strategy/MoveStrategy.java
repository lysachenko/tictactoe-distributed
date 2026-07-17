package com.lysachenko.session.strategy;

import com.lysachenko.common.Board;
import com.lysachenko.common.Symbol;
import java.util.ArrayList;
import java.util.List;

/**
 * Strategy for automatically choosing the next move for a given player, based on the current board state. Implementations are swappable so
 * new playing strategies (rule-based, minimax, etc.) can be added without touching the session orchestration logic
 */
public interface MoveStrategy {

  /**
   * @param board  current board as a 9-char string ('_' = empty cell)
   * @param player the symbol to move for
   * @return index (0..8) of the chosen empty cell
   * @throws IllegalStateException if no empty cell is available
   */
  int chooseMove(String board, Symbol player);

  /**
   * Returns the indices of all currently empty cells on the board.
   *
   * @throws IllegalStateException if there are no empty cells left
   */
  static List<Integer> emptyCells(String board) {
    List<Integer> cells = new ArrayList<>();
    for (int i = 0; i < board.length(); i++) {
      if (board.charAt(i) == Board.EMPTY_CELL) {
        cells.add(i);
      }
    }
    if (cells.isEmpty()) {
      throw new IllegalStateException("No empty cells available to move into");
    }
    return cells;
  }
}
