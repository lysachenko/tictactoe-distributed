package com.lysachenko.engine.controller.dto;

import java.time.Instant;

public record ErrorResponse(
    Instant timestamp,
    String error,
    String message
) {

  public static ErrorResponse of(String error, String message) {
    return new ErrorResponse(Instant.now(), error, message);
  }
}
