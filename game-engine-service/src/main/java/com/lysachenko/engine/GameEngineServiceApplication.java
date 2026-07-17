package com.lysachenko.engine;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(info = @Info(
    title = "Game Engine Service",
    description = "Manages Tic Tac Toe board state, move validation and outcome detection.",
    version = "1.0.0"
))
@SpringBootApplication
public class GameEngineServiceApplication {

  public static void main(String[] args) {
    SpringApplication.run(GameEngineServiceApplication.class, args);
  }
}
