package com.lysachenko.session.controller.dto;

import com.lysachenko.common.Symbol;

import java.time.Instant;

public record MoveRecordResponse(
    Symbol player,
    int position,
    Instant timestamp
) {

}
