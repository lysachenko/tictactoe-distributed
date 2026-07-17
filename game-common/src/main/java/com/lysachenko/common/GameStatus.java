package com.lysachenko.common;

public enum GameStatus {
  IN_PROGRESS,
  X_WON,
  O_WON,
  DRAW;

  public static boolean isTerminal(GameStatus status) {
    return status != IN_PROGRESS;
  }

}
