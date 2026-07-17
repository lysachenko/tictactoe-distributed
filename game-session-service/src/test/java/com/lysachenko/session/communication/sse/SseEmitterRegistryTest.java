package com.lysachenko.session.communication.sse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class SseEmitterRegistryTest {

  private final SseEmitterRegistry registry = new SseEmitterRegistry();

  @Test
  void registerReturnsANewEmitterEachTime() {
    SseEmitter first = registry.register("session-1");
    SseEmitter second = registry.register("session-1");

    assertThat(first).isNotNull();
    assertThat(second).isNotNull();
    assertThat(first).isNotSameAs(second);
  }

  @Test
  void sendToUnknownSessionDoesNotThrow() {
    assertThatCode(() -> registry.send("no-such-session", "payload")).doesNotThrowAnyException();
  }

  @Test
  void sendToRegisteredSessionDoesNotThrow() {
    registry.register("session-1");

    assertThatCode(() -> registry.send("session-1", "payload")).doesNotThrowAnyException();
  }
}
