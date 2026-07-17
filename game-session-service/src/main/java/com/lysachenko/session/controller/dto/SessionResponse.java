package com.lysachenko.session.controller.dto;

import com.lysachenko.session.model.Session;
import com.lysachenko.session.model.SessionStatus;

import java.time.Instant;
import java.util.List;

public record SessionResponse(
    String sessionId,
    String gameId,
    SessionStatus status,
    String board,
    Instant createdAt,
    List<MoveRecordResponse> moveHistory,
    String errorMessage
) {

  public static SessionResponse from(Session session) {
    List<MoveRecordResponse> history = session.getMoveHistory().stream()
        .map(moveRecord -> new MoveRecordResponse(moveRecord.player(), moveRecord.position(), moveRecord.timestamp()))
        .toList();
    return new SessionResponse(
        session.getSessionId(),
        session.getGameId(),
        session.getStatus(),
        session.getBoard(),
        session.getCreatedAt(),
        history,
        session.getErrorMessage()
    );
  }
}
