package com.lysachenko.session.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.support.locks.DefaultLockRegistry;
import org.springframework.integration.support.locks.LockRegistry;

@Configuration
public class LockRegistryConfig {

  @Bean
  public LockRegistry lockRegistry() {
    return new DefaultLockRegistry();
  }
}
