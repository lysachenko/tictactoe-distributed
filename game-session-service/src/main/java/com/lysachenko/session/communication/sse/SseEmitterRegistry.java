package com.lysachenko.session.communication.sse;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Tracks active SSE subscribers per session so {@link SseSessionUpdatePublisher} can push to them. Unlike the STOMP broker used by the
 * WebSocket mode, plain SSE has no built-in subscriber registry - this is that bookkeeping.
 *
 * <p>Only exists when {@code feature.realtime.mode=sse}; {@link SseSessionUpdatePublisher} and
 * {@link com.lysachenko.session.controller.SseStreamController} are the only other classes that depend on it, and they're gated behind the
 * same condition.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "feature.realtime", name = "mode", havingValue = "sse")
public class SseEmitterRegistry {

  private static final long EMITTER_TIMEOUT_MILLIS = 60_000L;

  private final ConcurrentHashMap<String, List<SseEmitter>> emittersBySession = new ConcurrentHashMap<>();

  /**
   * Registers a new subscriber for {@code sessionId} and returns the emitter to hand back to the client. Browsers' EventSource
   * auto-reconnects on timeout/error, so a moderate timeout (rather than none) just periodically recycles stale connections.
   */
  public SseEmitter register(String sessionId) {
    SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MILLIS);
    List<SseEmitter> emitters = emittersBySession.computeIfAbsent(sessionId, _ -> new CopyOnWriteArrayList<>());
    emitters.add(emitter);

    emitter.onCompletion(() -> remove(sessionId, emitter));
    emitter.onTimeout(() -> remove(sessionId, emitter));
    emitter.onError(_ -> remove(sessionId, emitter));

    return emitter;
  }

  /**
   * Sends {@code payload} to every subscriber currently registered for {@code sessionId}. A no-op if nobody is subscribed.
   */
  public void send(String sessionId, Object payload) {
    List<SseEmitter> emitters = emittersBySession.get(sessionId);
    if (emitters == null || emitters.isEmpty()) {
      return;
    }
    for (SseEmitter emitter : emitters) {
      try {
        emitter.send(payload);
      } catch (IOException e) {
        log.debug("Failed to send SSE event for session {}, dropping subscriber", sessionId, e);
        remove(sessionId, emitter);
      }
    }
  }

  private void remove(String sessionId, SseEmitter emitter) {
    emittersBySession.computeIfPresent(sessionId, (_, emitters) -> {
      emitters.remove(emitter);
      return emitters.isEmpty() ? null : emitters;
    });
  }
}
