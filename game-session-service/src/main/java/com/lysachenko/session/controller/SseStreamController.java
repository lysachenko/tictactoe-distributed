package com.lysachenko.session.controller;

import com.lysachenko.session.communication.sse.SseEmitterRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Exposes the SSE subscription endpoint for real-time session updates. Kept separate from {@link SessionController} on purpose: the core
 * REST API must never depend on {@link SseEmitterRegistry}. This controller - and that dependency - only exist at all when
 * {@code feature.realtime.mode=sse}; in any other mode this endpoint simply isn't mapped.
 */
@Tag(name = "Sessions", description = "Game session lifecycle and automated gameplay")
@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "feature.realtime", name = "mode", havingValue = "sse")
public class SseStreamController {

  private final SseEmitterRegistry registry;

  @Operation(
      summary = "Subscribe to live session updates (SSE)",
      description = "Only mapped when feature.realtime.mode=sse. Streams the same payload as GET /api/v1/sessions/{id} after every move, "
          + "as server-sent events, until the game finishes or the connection drops."
  )
  @GetMapping(path = "/{sessionId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(@Parameter(description = "Session to subscribe to") @PathVariable String sessionId) {
    return registry.register(sessionId);
  }
}
