package com.lysachenko.session.communication.websocket;

import static org.mockito.Mockito.verify;

import com.lysachenko.session.controller.dto.SessionResponse;
import com.lysachenko.session.model.Session;
import com.lysachenko.session.model.SessionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@ExtendWith(MockitoExtension.class)
class WebSocketSessionUpdatePublisherTest {

  @Mock
  private SimpMessagingTemplate messagingTemplate;

  @Test
  void publishSendsSessionStateToItsOwnTopic() {
    WebSocketSessionUpdatePublisher publisher = new WebSocketSessionUpdatePublisher(messagingTemplate);
    Session session = new Session("session-1");
    session.setStatus(SessionStatus.IN_PROGRESS);
    session.setBoard("X________");

    publisher.publish(session);

    verify(messagingTemplate).convertAndSend("/topic/sessions/session-1", SessionResponse.from(session));
  }
}
