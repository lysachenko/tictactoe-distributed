package com.lysachenko.session.model;

import com.lysachenko.common.GameStatus;

public enum SessionStatus {
  CREATED,
  IN_PROGRESS,
  X_WON,
  O_WON,
  DRAW,
  FAILED;

  /**
   * Maps the Engine's game-level status onto the richer session-level one. A separate enum (not a reuse of {@link GameStatus}) because a
   * session tracks workflow states - {@code CREATED} before the game exists yet, {@code FAILED} on communication errors - that have no
   * equivalent in the Engine's domain.
   */
  public static SessionStatus from(GameStatus engineStatus) {
    return switch (engineStatus) {
      case IN_PROGRESS -> IN_PROGRESS;
      case X_WON -> X_WON;
      case O_WON -> O_WON;
      case DRAW -> DRAW;
    };
  }
}
