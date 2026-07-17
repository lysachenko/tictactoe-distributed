package com.lysachenko.engine.service;

import com.lysachenko.common.Board;
import com.lysachenko.common.GameStatus;
import com.lysachenko.common.Symbol;
import com.lysachenko.engine.exception.GameAlreadyFinishedException;
import com.lysachenko.engine.exception.GameNotFoundException;
import com.lysachenko.engine.exception.InvalidMoveException;
import com.lysachenko.engine.model.Game;
import com.lysachenko.engine.repository.GameRepository;
import java.util.concurrent.locks.Lock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.support.locks.LockRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class GameService {

  private final GameRepository gameRepository;
  private final LockRegistry lockRegistry;

  @Transactional
  public void createGame(String gameId) {
    if (gameRepository.existsById(gameId)) {
      log.warn("Rejected createGame: game {} already exists", gameId);
      throw new InvalidMoveException("Game already exists: " + gameId);
    }
    gameRepository.save(new Game(gameId));
    log.info("Created game {}", gameId);
  }

  @Transactional(readOnly = true)
  public Game getGame(String gameId) {
    return gameRepository.findById(gameId)
        .orElseThrow(() -> {
          log.warn("Game {} not found", gameId);
          return new GameNotFoundException(gameId);
        });
  }

  @Transactional
  public Game applyMove(String gameId, Symbol player, int position) {
    Lock lock = lockRegistry.obtain(gameId);
    lock.lock();
    try {
      Game game = gameRepository.findById(gameId)
          .orElseGet(() -> {
            log.info("Game {} not found on move, creating it implicitly", gameId);
            return gameRepository.save(new Game(gameId));
          });

      if (GameStatus.isTerminal(game.getStatus())) {
        log.warn("Rejected move for game {}: already finished with status {}", gameId, game.getStatus());
        throw new GameAlreadyFinishedException(gameId);
      }

      char[] cells = game.boardAsArray();
      if (position < 0 || position >= Board.SIZE) {
        log.warn("Rejected move for game {}: position {} out of bounds", gameId, position);
        throw new InvalidMoveException("Position out of bounds: " + position);
      }
      if (cells[position] != Board.EMPTY_CELL) {
        log.warn("Rejected move for game {}: cell {} already occupied", gameId, position);
        throw new InvalidMoveException("Cell already occupied: " + position);
      }

      cells[position] = player.getCode();
      game.applyBoard(cells);
      GameStatus status = evaluateStatus(cells);
      game.setStatus(status);

      Game saved = gameRepository.save(game);
      log.info("Game {}: {} -> cell {} (board={}, status={})", gameId, player, position, saved.getBoard(), status);
      return saved;
    } finally {
      lock.unlock();
    }
  }

  /**
   * Checks every {@link Board#WINNING_LINES} triple for three matching non-empty cells; e.g. {@code "XXX______"} matches line
   * {0,1,2} and returns {@link GameStatus#X_WON}. If no line matches: {@link GameStatus#DRAW} when the board is full, otherwise
   * {@link GameStatus#IN_PROGRESS}.
   */
  private GameStatus evaluateStatus(char[] cells) {
    for (int[] line : Board.WINNING_LINES) {
      char a = cells[line[0]];
      char b = cells[line[1]];
      char c = cells[line[2]];
      if (a != Board.EMPTY_CELL && a == b && b == c) {
        return a == Symbol.X.getCode() ? GameStatus.X_WON : GameStatus.O_WON;
      }
    }
    return isBoardFull(cells) ? GameStatus.DRAW : GameStatus.IN_PROGRESS;
  }

  private boolean isBoardFull(char[] cells) {
    for (char cell : cells) {
      if (cell == Board.EMPTY_CELL) {
        return false;
      }
    }
    return true;
  }
}
