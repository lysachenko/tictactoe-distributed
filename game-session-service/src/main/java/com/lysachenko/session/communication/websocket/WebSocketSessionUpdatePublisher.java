package com.lysachenko.session.communication.websocket;

import com.lysachenko.session.controller.dto.SessionResponse;
import com.lysachenko.session.model.Session;
import com.lysachenko.session.communication.SessionUpdatePublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * Pushes the current session state to {@code /topic/sessions/{id}} over STOMP after every move.
 * Only registered when {@code feature.realtime.mode=websocket} - see
 * {@link com.lysachenko.session.config.WebSocketConfig}, which is what makes the
 * {@link SimpMessagingTemplate} bean this depends on available in the first place.
 */
@Component
@ConditionalOnProperty(prefix = "feature.realtime", name = "mode", havingValue = "websocket")
public class WebSocketSessionUpdatePublisher implements SessionUpdatePublisher {

  private static final String SESSION_TOPIC_PREFIX = "/topic/sessions/";

  private final SimpMessagingTemplate messagingTemplate;

  public WebSocketSessionUpdatePublisher(SimpMessagingTemplate messagingTemplate) {
    this.messagingTemplate = messagingTemplate;
  }

  @Override
  public void publish(Session session) {
    messagingTemplate.convertAndSend(SESSION_TOPIC_PREFIX + session.getSessionId(), SessionResponse.from(session));
  }
}
