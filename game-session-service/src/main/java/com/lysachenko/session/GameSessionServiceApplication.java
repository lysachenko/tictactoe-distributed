package com.lysachenko.session;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(info = @Info(
    title = "Game Session Service",
    description = "Manages game sessions and automates gameplay via the Game Engine Service.",
    version = "1.0.0"
))
@SpringBootApplication
public class GameSessionServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(GameSessionServiceApplication.class, args);
  }
}
