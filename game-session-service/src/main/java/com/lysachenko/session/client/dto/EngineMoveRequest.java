package com.lysachenko.session.client.dto;

import com.lysachenko.common.Symbol;

public record EngineMoveRequest(
    Symbol player,
    Integer position
) {

}
