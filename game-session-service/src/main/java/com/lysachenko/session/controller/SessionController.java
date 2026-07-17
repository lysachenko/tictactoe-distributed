package com.lysachenko.session.controller;

import com.lysachenko.session.controller.dto.SessionResponse;
import com.lysachenko.session.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Session lifecycle API: create a session, run the automated game to completion against the Game Engine Service, and read back the outcome.
 * A session's id doubles as the underlying game's id.
 */
@Tag(name = "Sessions", description = "Game session lifecycle and automated gameplay")
@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
public class SessionController {

  private final SessionService sessionService;

  @Operation(summary = "Create a session",
      description = "Registers a new session and a matching game with the Engine. The game doesn't start moving until /simulate is called.")
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public SessionResponse createSession() {
    var session = sessionService.createSession();
    return SessionResponse.from(session);
  }

  @Operation(summary = "Run the automated game to completion",
      description = "Alternates X/O moves via the configured MoveStrategy until the game ends, "
          + "pushing each step to real-time subscribers along the way, and returns the final state.")
  @PostMapping("/{sessionId}/simulate")
  public SessionResponse simulate(@Parameter(description = "Session to simulate") @PathVariable String sessionId) {
    var session = sessionService.simulate(sessionId);
    return SessionResponse.from(session);
  }

  @Operation(summary = "Get the current session state", description = "Returns the board, status and move history for an existing session.")
  @GetMapping("/{sessionId}")
  public SessionResponse getSession(@Parameter(description = "Session to look up") @PathVariable String sessionId) {
    var session = sessionService.getSession(sessionId);
    return SessionResponse.from(session);
  }
}
