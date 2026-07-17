package com.lysachenko.session.client.dto;

import com.lysachenko.common.GameStatus;

public record EngineGameStateResponse(
    String gameId,
    String board,
    GameStatus status
) {

}
