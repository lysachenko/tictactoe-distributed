package com.lysachenko.session.strategy;

import com.lysachenko.common.Symbol;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Picks uniformly at random among the currently empty cells.
 * Active when {@code game-session.move-strategy} is {@code random} (the default).
 */
@Component
@ConditionalOnProperty(prefix = "game-session", name = "move-strategy", havingValue = "random", matchIfMissing = true)
public class RandomMoveStrategy implements MoveStrategy {

  @Override
  public int chooseMove(String board, Symbol player) {
    List<Integer> emptyCells = MoveStrategy.emptyCells(board);
    return emptyCells.get(ThreadLocalRandom.current().nextInt(emptyCells.size()));
  }
}
