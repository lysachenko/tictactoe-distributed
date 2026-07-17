package com.lysachenko.engine.controller.dto;

import com.lysachenko.common.GameStatus;
import com.lysachenko.engine.model.Game;

public record GameStateResponse(
    String gameId,
    String board,
    GameStatus status
) {

  public static GameStateResponse from(Game game) {
    return new GameStateResponse(game.getId(), game.getBoard(), game.getStatus());
  }
}
