package com.lysachenko.session.communication;

import com.lysachenko.session.model.Session;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default publisher when {@code feature.realtime.mode} is {@code none} (or unset): there is no
 * real-time channel, so clients are expected to poll {@code GET /sessions/{id}} instead, and
 * there is nothing to push here.
 */
@Component
@ConditionalOnProperty(prefix = "feature.realtime", name = "mode", havingValue = "none", matchIfMissing = true)
public class NoopSessionUpdatePublisher implements SessionUpdatePublisher {

  @Override
  public void publish(Session session) {
    // Intentionally does nothing - realtime push is disabled.
  }
}
