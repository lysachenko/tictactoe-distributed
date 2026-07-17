package com.lysachenko.session.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP-over-WebSocket push channel for live session updates, active only when
 * {@code feature.realtime.mode=websocket}. When some other mode is selected, this configuration -
 * and the {@code SimpMessagingTemplate} bean it enables - simply doesn't exist.
 */
@Configuration
@EnableWebSocketMessageBroker
@ConditionalOnProperty(prefix = "feature.realtime", name = "mode", havingValue = "websocket")
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

  @Override
  public void configureMessageBroker(MessageBrokerRegistry registry) {
    registry.enableSimpleBroker("/topic");
  }

  @Override
  public void registerStompEndpoints(StompEndpointRegistry registry) {
    // Browsers connect through the API Gateway's /gs/ws route (reactive/Netty, proxies WebSocket
    // upgrades natively), not to this port directly.
    registry.addEndpoint("/ws")
        .setAllowedOriginPatterns("*")
        .withSockJS();
  }
}
