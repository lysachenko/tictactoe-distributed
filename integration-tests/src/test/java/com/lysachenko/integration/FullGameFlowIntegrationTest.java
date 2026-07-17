package com.lysachenko.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lysachenko.engine.GameEngineServiceApplication;
import com.lysachenko.session.GameSessionServiceApplication;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.ServerPortInfoApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Full-stack integration test satisfying the assignment's "Integration Testing" requirement: boots the REAL Game Engine Service and the
 * REAL Game Session Service as separate Spring contexts on random ports (no mocking of the HTTP boundary between them) and drives a
 * complete automated game end to end: session creation -> move simulation -> game outcome determination.
 */
class FullGameFlowIntegrationTest {

  private static ConfigurableApplicationContext engineContext;
  private static ConfigurableApplicationContext sessionContext;
  private static RestClient sessionApiClient;

  @BeforeAll
  static void startServices() {
    engineContext = new SpringApplicationBuilder(GameEngineServiceApplication.class)
        .initializers(new ServerPortInfoApplicationContextInitializer())
        .run(
            "--server.port=0",
            "--spring.datasource.url=jdbc:h2:mem:integration-engine;DB_CLOSE_DELAY=-1"
        );
    int enginePort = Integer.parseInt(
        engineContext.getEnvironment().getProperty("local.server.port"));

    sessionContext = new SpringApplicationBuilder(GameSessionServiceApplication.class)
        .initializers(new ServerPortInfoApplicationContextInitializer())
        .run(
            "--server.port=0",
            "--game-engine.base-url=http://localhost:" + enginePort,
            // No pacing needed here - these tests only care about the final outcome, not watching
            // it happen; production uses game-session.move-delay-ms from application.yml.
            "--game-session.move-delay-ms=0"
        );
    int sessionPort = Integer.parseInt(
        sessionContext.getEnvironment().getProperty("local.server.port"));

    sessionApiClient = RestClient.builder()
        .baseUrl("http://localhost:" + sessionPort)
        .build();
  }

  @AfterAll
  static void stopServices() {
    if (sessionContext != null) {
      SpringApplication.exit(sessionContext);
    }
    if (engineContext != null) {
      SpringApplication.exit(engineContext);
    }
  }

  @Test
  void automatedGame_playsToCompletionThroughRealServices() {
    // 1. Create session -> Session Service registers a game with the real Engine Service
    Map<String, Object> created = sessionApiClient.post()
        .uri("/api/v1/sessions")
        .retrieve()
        .body(Map.class);

    assertThat(created).isNotNull();
    String sessionId = (String) created.get("sessionId");
    assertThat(sessionId).isNotBlank();
    assertThat(created)
        .containsEntry("status", "CREATED")
        .containsEntry("board", "_________");

    // 2. Trigger automated simulation -> alternating real moves against the real Engine Service
    ResponseEntity<Map> simulateResponse = sessionApiClient.post()
        .uri("/api/v1/sessions/{id}/simulate", sessionId)
        .retrieve()
        .toEntity(Map.class);

    assertThat(simulateResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    Map<String, Object> finalState = simulateResponse.getBody();
    assertThat(finalState).isNotNull();

    // 3. Outcome must be a terminal status, board must be internally consistent
    String status = (String) finalState.get("status");
    assertThat(status).isIn("X_WON", "O_WON", "DRAW");

    String board = (String) finalState.get("board");
    assertThat(board).hasSize(9);

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> history = (List<Map<String, Object>>) finalState.get("moveHistory");
    assertThat(history).isNotEmpty();
    assertThat(history).hasSizeLessThanOrEqualTo(9);

    // Board must contain exactly as many filled cells as moves played
    long filledCells = board.chars().filter(c -> c != '_').count();
    assertThat(filledCells).isEqualTo(history.size());

    // 4. Re-fetching session must reflect the same terminal state (state persisted correctly)
    Map<String, Object> refetched = sessionApiClient.get()
        .uri("/api/v1/sessions/{id}", sessionId)
        .retrieve()
        .body(Map.class);

    assertThat(refetched)
        .containsEntry("status", status)
        .containsEntry("board", board);
  }

  @Test
  void multipleConcurrentSessions_doNotInterfereWithEachOther() throws InterruptedException {
    int sessionCount = 5;
    Thread[] threads = new Thread[sessionCount];
    String[] outcomes = new String[sessionCount];
    Exception[] failures = new Exception[sessionCount];

    for (int i = 0; i < sessionCount; i++) {
      final int idx = i;
      threads[i] = new Thread(() -> {
        try {
          Map<String, Object> created = sessionApiClient.post()
              .uri("/api/v1/sessions")
              .retrieve()
              .body(Map.class);
          String sessionId = (String) created.get("sessionId");

          Map<String, Object> result = sessionApiClient.post()
              .uri("/api/v1/sessions/{id}/simulate", sessionId)
              .retrieve()
              .body(Map.class);

          outcomes[idx] = (String) result.get("status");
        } catch (Exception e) {
          failures[idx] = e;
        }
      });
    }

    for (Thread t : threads) {
      t.start();
    }
    for (Thread t : threads) {
      t.join();
    }

    for (int i = 0; i < sessionCount; i++) {
      assertThat(failures[i]).as("session %d should not fail", i).isNull();
      assertThat(outcomes[i]).as("session %d outcome", i).isIn("X_WON", "O_WON", "DRAW");
    }
  }

  @Test
  void unknownSession_returns404ThroughRealStack() {
    ThrowingCallable callable = () -> sessionApiClient.get()
        .uri("/api/v1/sessions/{id}", "does-not-exist")
        .retrieve()
        .toBodilessEntity();
    assertThatThrownBy(callable)
        .isInstanceOf(HttpClientErrorException.class)
        .extracting(ex -> ((HttpClientErrorException) ex).getStatusCode())
        .isEqualTo(HttpStatus.NOT_FOUND);
  }
}
