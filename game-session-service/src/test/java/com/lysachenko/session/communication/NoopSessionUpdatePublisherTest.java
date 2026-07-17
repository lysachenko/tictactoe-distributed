package com.lysachenko.session.communication;

import static org.assertj.core.api.Assertions.assertThatCode;

import com.lysachenko.session.model.Session;
import org.junit.jupiter.api.Test;

class NoopSessionUpdatePublisherTest {

  private final NoopSessionUpdatePublisher publisher = new NoopSessionUpdatePublisher();

  @Test
  void publishDoesNothingAndNeverThrows() {
    Session session = new Session("session-1");

    assertThatCode(() -> publisher.publish(session)).doesNotThrowAnyException();
  }
}
