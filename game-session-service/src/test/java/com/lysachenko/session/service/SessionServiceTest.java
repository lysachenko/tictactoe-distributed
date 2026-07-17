package com.lysachenko.session.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lysachenko.common.GameStatus;
import com.lysachenko.common.Symbol;
import com.lysachenko.session.client.GameEngineClient;
import com.lysachenko.session.client.dto.EngineGameStateResponse;
import com.lysachenko.session.communication.SessionUpdatePublisher;
import com.lysachenko.session.exception.SessionNotFoundException;
import com.lysachenko.session.model.Session;
import com.lysachenko.session.model.SessionStatus;
import com.lysachenko.session.repository.SessionRepository;
import com.lysachenko.session.strategy.MoveStrategy;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.integration.support.locks.DefaultLockRegistry;

@ExtendWith(MockitoExtension.class)
class SessionServiceTest {

  @Mock
  private GameEngineClient gameEngineClient;

  @Mock
  private MoveStrategy moveStrategy;

  @Mock
  private SessionUpdatePublisher updatePublisher;

  @Mock
  private SessionRepository sessionRepository;

  private final Map<String, Session> store = new ConcurrentHashMap<>();

  private SessionService sessionService;

  @BeforeEach
  void setUp() {
    store.clear();
    lenient().when(sessionRepository.save(any(Session.class))).thenAnswer(invocation -> {
      Session session = invocation.getArgument(0);
      store.put(session.getSessionId(), session);
      return session;
    });
    lenient().when(sessionRepository.findById(anyString()))
        .thenAnswer(invocation -> Optional.ofNullable(store.get((String) invocation.getArgument(0))));

    sessionService = new SessionService(
        gameEngineClient, moveStrategy, updatePublisher,
        sessionRepository, new DefaultLockRegistry()
    );
  }

  @Test
  void createSession_registersGameWithEngine() {
    Session session = sessionService.createSession();

    assertThat(session.getStatus()).isEqualTo(SessionStatus.CREATED);
    verify(gameEngineClient).createGame(session.getGameId());
  }

  @Test
  void getSession_throwsWhenMissing() {
    assertThatThrownBy(() -> sessionService.getSession("unknown"))
        .isInstanceOf(SessionNotFoundException.class);
  }

  @Test
  void simulate_playsUntilWinAndRecordsHistory() {
    Session session = sessionService.createSession();
    String gameId = session.getGameId();

    // Sequence: 3 in-progress polls interleaved with moves, 4th move wins for X
    when(gameEngineClient.getGame(gameId))
        .thenReturn(state("_________", GameStatus.IN_PROGRESS))
        .thenReturn(state("X________", GameStatus.IN_PROGRESS))
        .thenReturn(state("XO_______", GameStatus.IN_PROGRESS))
        .thenReturn(state("X_X______", GameStatus.IN_PROGRESS)); // will be superseded by move responses below

    when(moveStrategy.chooseMove(anyString(), eq(Symbol.X)))
        .thenReturn(0, 2, 4);
    when(moveStrategy.chooseMove(anyString(), eq(Symbol.O)))
        .thenReturn(3);

    when(gameEngineClient.submitMove(gameId, Symbol.X, 0))
        .thenReturn(state("X________", GameStatus.IN_PROGRESS));
    when(gameEngineClient.submitMove(gameId, Symbol.O, 3))
        .thenReturn(state("X__O_____", GameStatus.IN_PROGRESS));
    when(gameEngineClient.submitMove(gameId, Symbol.X, 2))
        .thenReturn(state("X_XO_____", GameStatus.IN_PROGRESS));
    when(gameEngineClient.submitMove(gameId, Symbol.X, 4))
        .thenReturn(state("X_XOX____", GameStatus.X_WON));

    Session result = sessionService.simulate(session.getSessionId());

    assertThat(result.getStatus()).isEqualTo(SessionStatus.X_WON);
    assertThat(result.getBoard()).isEqualTo("X_XOX____");
    assertThat(result.getMoveHistory()).isNotEmpty();
    verify(updatePublisher, atLeastOnce()).publish(any(Session.class));
  }

  @Test
  void simulate_marksSessionFailedOnEngineError() {
    Session session = sessionService.createSession();
    when(gameEngineClient.getGame(session.getGameId()))
        .thenThrow(new RuntimeException("engine unavailable"));

    String sessionId = session.getSessionId();
    assertThatThrownBy(() -> sessionService.simulate(sessionId))
        .isInstanceOf(RuntimeException.class);

    assertThat(session.getStatus()).isEqualTo(SessionStatus.FAILED);
    assertThat(session.getErrorMessage()).contains("engine unavailable");
  }

  @Test
  void simulate_serializesConcurrentCallsForTheSameSession() throws Exception {
    Session session = sessionService.createSession();

    // getGame/submitMove return a constant in-progress state, so both calls just run the loop to its Board.SIZE
    // iteration cap - this test isn't about game correctness, only about whether the two simulate() calls for the
    // same session are ever inside the loop at the same time.
    when(gameEngineClient.getGame(anyString())).thenReturn(state("_________", GameStatus.IN_PROGRESS));
    when(gameEngineClient.submitMove(anyString(), any(Symbol.class), anyInt()))
        .thenReturn(state("X________", GameStatus.IN_PROGRESS));

    AtomicInteger concurrentCalls = new AtomicInteger(0);
    AtomicBoolean overlapDetected = new AtomicBoolean(false);
    when(moveStrategy.chooseMove(anyString(), any(Symbol.class))).thenAnswer(_ -> {
      if (concurrentCalls.incrementAndGet() > 1) {
        overlapDetected.set(true);
      }
      try {
        Thread.sleep(20);
      } finally {
        concurrentCalls.decrementAndGet();
      }
      return 0;
    });

    ExecutorService executor = Executors.newFixedThreadPool(2);
    Future<Session> first = executor.submit(() -> sessionService.simulate(session.getSessionId()));
    Future<Session> second = executor.submit(() -> sessionService.simulate(session.getSessionId()));

    first.get(5, TimeUnit.SECONDS);
    second.get(5, TimeUnit.SECONDS);
    executor.shutdown();

    assertThat(overlapDetected).isFalse();
  }

  private EngineGameStateResponse state(String board, GameStatus status) {
    return new EngineGameStateResponse("game-id", board, status);
  }
}
