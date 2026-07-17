package com.lysachenko.session.communication.sse;

import com.lysachenko.session.controller.dto.SessionResponse;
import com.lysachenko.session.model.Session;
import com.lysachenko.session.communication.SessionUpdatePublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Pushes the current session state to every SSE subscriber after each move. Only registered when {@code feature.realtime.mode=sse}.
 */
@Component
@ConditionalOnProperty(prefix = "feature.realtime", name = "mode", havingValue = "sse")
public class SseSessionUpdatePublisher implements SessionUpdatePublisher {

  private final SseEmitterRegistry registry;

  public SseSessionUpdatePublisher(SseEmitterRegistry registry) {
    this.registry = registry;
  }

  @Override
  public void publish(Session session) {
    registry.send(session.getSessionId(), SessionResponse.from(session));
  }
}
