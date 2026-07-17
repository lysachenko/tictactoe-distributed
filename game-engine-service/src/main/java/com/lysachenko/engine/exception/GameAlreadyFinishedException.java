package com.lysachenko.engine.exception;

public class GameAlreadyFinishedException extends RuntimeException {

  public GameAlreadyFinishedException(String gameId) {
    super("Game already finished: " + gameId);
  }
}