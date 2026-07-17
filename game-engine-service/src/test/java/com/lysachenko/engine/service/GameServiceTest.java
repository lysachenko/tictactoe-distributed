package com.lysachenko.engine.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.lysachenko.common.GameStatus;
import com.lysachenko.common.Symbol;
import com.lysachenko.engine.exception.GameAlreadyFinishedException;
import com.lysachenko.engine.exception.InvalidMoveException;
import com.lysachenko.engine.model.Game;
import com.lysachenko.engine.repository.GameRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.integration.support.locks.DefaultLockRegistry;

@ExtendWith(MockitoExtension.class)
class GameServiceTest {

  @Mock
  private GameRepository gameRepository;

  private final Map<String, Game> store = new ConcurrentHashMap<>();

  private GameService gameService;

  @BeforeEach
  void setUp() {
    store.clear();
    when(gameRepository.save(ArgumentMatchers.any(Game.class)))
        .thenAnswer(invocation -> {
          Game game = invocation.getArgument(0);
          store.put(game.getId(), game);
          return game;
        });
    lenient().when(gameRepository.findById(anyString()))
        .thenAnswer(invocation -> Optional.ofNullable(store.get((String) invocation.getArgument(0))));
    when(gameRepository.existsById(anyString()))
        .thenAnswer(invocation -> store.containsKey((String) invocation.getArgument(0)));

    gameService = new GameService(gameRepository, new DefaultLockRegistry());
  }

  @Test
  void createGame_rejectsDuplicateId() {
    String gameId = "game-1";
    gameService.createGame(gameId);

    assertThatThrownBy(() -> gameService.createGame(gameId))
        .isInstanceOf(InvalidMoveException.class);
  }

  @Test
  void applyMove_placesSymbolOnBoard() {
    String gameId = "game-1";
    gameService.createGame(gameId);

    Game updated = gameService.applyMove(gameId, Symbol.X, 4);

    assertThat(updated.getBoard().charAt(4)).isEqualTo('X');
    assertThat(updated.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
  }

  @Test
  void applyMove_rejectsOccupiedCell() {
    String gameId = "game-1";
    gameService.createGame(gameId);
    gameService.applyMove(gameId, Symbol.X, 0);

    assertThatThrownBy(() -> gameService.applyMove(gameId, Symbol.O, 0))
        .isInstanceOf(InvalidMoveException.class)
        .hasMessageContaining("occupied");
  }

  @Test
  void applyMove_rejectsOutOfBoundsPosition() {
    String gameId = "game-1";
    gameService.createGame(gameId);

    assertThatThrownBy(() -> gameService.applyMove(gameId, Symbol.X, 9))
        .isInstanceOf(InvalidMoveException.class);
  }

  @Test
  void applyMove_detectsRowWin() {
    String gameId = "game-1";
    gameService.createGame(gameId);
    gameService.applyMove(gameId, Symbol.X, 0);
    gameService.applyMove(gameId, Symbol.O, 3);
    gameService.applyMove(gameId, Symbol.X, 1);
    gameService.applyMove(gameId, Symbol.O, 4);
    Game result = gameService.applyMove(gameId, Symbol.X, 2);

    assertThat(result.getStatus()).isEqualTo(GameStatus.X_WON);
  }

  @Test
  void applyMove_detectsDiagonalWin() {
    String gameId = "game-1";
    gameService.createGame(gameId);
    gameService.applyMove(gameId, Symbol.O, 0);
    gameService.applyMove(gameId, Symbol.X, 1);
    gameService.applyMove(gameId, Symbol.O, 4);
    gameService.applyMove(gameId, Symbol.X, 2);
    Game result = gameService.applyMove(gameId, Symbol.O, 8);

    assertThat(result.getStatus()).isEqualTo(GameStatus.O_WON);
  }

  @Test
  void applyMove_detectsDraw() {
    String gameId = "game-1";
    gameService.createGame(gameId);
    // Final board:
    // X O X
    // X O O
    // O X X
    int[] xMoves = {0, 2, 3, 7, 8};
    int[] oMoves = {1, 4, 5, 6};
    for (int i = 0; i < oMoves.length; i++) {
      gameService.applyMove(gameId, Symbol.X, xMoves[i]);
      gameService.applyMove(gameId, Symbol.O, oMoves[i]);
    }
    Game result = gameService.applyMove(gameId, Symbol.X, xMoves[4]);

    assertThat(result.getStatus()).isEqualTo(GameStatus.DRAW);
  }

  @Test
  void applyMove_rejectsMoveAfterGameFinished() {
    String gameId = "game-1";
    gameService.createGame(gameId);
    gameService.applyMove(gameId, Symbol.X, 0);
    gameService.applyMove(gameId, Symbol.O, 3);
    gameService.applyMove(gameId, Symbol.X, 1);
    gameService.applyMove(gameId, Symbol.O, 4);
    gameService.applyMove(gameId, Symbol.X, 2); // X wins here

    assertThatThrownBy(() -> gameService.applyMove(gameId, Symbol.O, 5))
        .isInstanceOf(GameAlreadyFinishedException.class);
  }

  @Test
  void applyMove_underConcurrentRequestsToSameGameDoesNotLoseUpdates() throws Exception {
    String gameId = "game-1";
    gameService.createGame(gameId);

    // 4 distinct cells, deliberately not forming a line for either symbol so the outcome is order-independent:
    // whichever thread wins the race for the lock, the final board must contain all 4 moves with none overwritten.
    int[] positions = {0, 1, 2, 3};
    Symbol[] players = {Symbol.X, Symbol.O, Symbol.X, Symbol.O};

    ExecutorService executor = Executors.newFixedThreadPool(positions.length);
    CountDownLatch ready = new CountDownLatch(positions.length);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<Game>> futures = new ArrayList<>();

    for (int i = 0; i < positions.length; i++) {
      int idx = i;
      futures.add(executor.submit(() -> {
        ready.countDown();
        start.await();
        return gameService.applyMove(gameId, players[idx], positions[idx]);
      }));
    }

    ready.await();
    start.countDown();
    for (Future<Game> future : futures) {
      future.get(5, TimeUnit.SECONDS);
    }
    executor.shutdown();

    Game finalState = gameService.getGame(gameId);
    assertThat(finalState.getBoard()).isEqualTo("XOXO_____");
    assertThat(finalState.getStatus()).isEqualTo(GameStatus.IN_PROGRESS);
  }
}
