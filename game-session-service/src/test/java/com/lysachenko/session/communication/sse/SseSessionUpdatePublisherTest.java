package com.lysachenko.session.communication.sse;

import static org.mockito.Mockito.verify;

import com.lysachenko.session.controller.dto.SessionResponse;
import com.lysachenko.session.model.Session;
import com.lysachenko.session.model.SessionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SseSessionUpdatePublisherTest {

  @Mock
  private SseEmitterRegistry registry;

  @Test
  void publishSendsSessionStateToTheRegistry() {
    SseSessionUpdatePublisher publisher = new SseSessionUpdatePublisher(registry);
    Session session = new Session("session-1");
    session.setStatus(SessionStatus.IN_PROGRESS);
    session.setBoard("X________");

    publisher.publish(session);

    verify(registry).send("session-1", SessionResponse.from(session));
  }
}
