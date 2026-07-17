package com.lysachenko.session.strategy;

import com.lysachenko.common.Board;
import com.lysachenko.common.Symbol;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Slightly smarter than random: prefers a winning move if one exists, then blocks the opponent's winning move, then takes the center, then
 * a corner, then falls back to random. Demonstrates that MoveStrategy is swappable without touching SessionService. Active when
 * {@code game-session.move-strategy} is {@code rule-based}.
 */
@Component
@ConditionalOnProperty(prefix = "game-session", name = "move-strategy", havingValue = "rule-based")
public class RuleBasedMoveStrategy implements MoveStrategy {

  private static final int CENTER_INDEX = 4;
  private static final int[] CORNERS = new int[]{0, 2, 6, 8};

  @Override
  public int chooseMove(String board, Symbol player) {
    char currentSymbol = player.getCode();
    char opponentSymbol = Symbol.opposite(player).getCode();

    Integer winningMove = findLineCompletingMove(board, currentSymbol);
    if (winningMove != null) {
      return winningMove;
    }

    Integer blockingMove = findLineCompletingMove(board, opponentSymbol);
    if (blockingMove != null) {
      return blockingMove;
    }

    if (board.charAt(CENTER_INDEX) == Board.EMPTY_CELL) {
      return CENTER_INDEX;
    }

    List<Integer> emptyCorners = new ArrayList<>();
    for (int corner : CORNERS) {
      if (board.charAt(corner) == Board.EMPTY_CELL) {
        emptyCorners.add(corner);
      }
    }
    if (!emptyCorners.isEmpty()) {
      return emptyCorners.get(ThreadLocalRandom.current().nextInt(emptyCorners.size()));
    }

    List<Integer> emptyCells = MoveStrategy.emptyCells(board);
    return emptyCells.get(ThreadLocalRandom.current().nextInt(emptyCells.size()));
  }

  /**
   * Returns an empty cell that, if filled with {@code symbol}, would complete a winning line - i.e. two cells of the line already hold
   * {@code symbol} and the third is empty. Used both to find a winning move for the mover and to find a blocking move against the
   * opponent.
   */
  private Integer findLineCompletingMove(String board, char symbol) {
    for (int[] line : Board.WINNING_LINES) {
      int filled = 0;
      int emptyIndex = -1;
      for (int idx : line) {
        char filledSymbol = board.charAt(idx);
        if (filledSymbol == symbol) {
          filled++;
        } else if (filledSymbol == Board.EMPTY_CELL) {
          emptyIndex = idx;
        }
      }
      if (filled == 2 && emptyIndex != -1) {
        return emptyIndex;
      }
    }
    return null;
  }
}
