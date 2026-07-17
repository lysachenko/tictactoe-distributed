package com.lysachenko.engine.controller.dto;

import com.lysachenko.common.Symbol;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MoveRequest(
    @NotNull Symbol player,
    @Min(0) @Max(8) Integer position
) {

}
