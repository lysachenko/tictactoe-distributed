package com.lysachenko.session.communication;

import com.lysachenko.session.communication.sse.SseSessionUpdatePublisher;
import com.lysachenko.session.communication.websocket.WebSocketSessionUpdatePublisher;
import com.lysachenko.session.model.Session;

/**
 * Publishes session updates for real-time clients. Whether anything actually gets sent depends on which implementation is wired in,
 * selected via {@code feature.realtime.mode}: {@link WebSocketSessionUpdatePublisher} ({@code websocket}),
 * {@link SseSessionUpdatePublisher} ({@code sse}), or {@link NoopSessionUpdatePublisher} ({@code none}, the default).
 * {@link com.lysachenko.session.service.SessionService} always has exactly one of these injected and calls it unconditionally, so it never
 * has to know or care which one it got.
 */
public interface SessionUpdatePublisher {

  void publish(Session session);

}
