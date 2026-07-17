package com.lysachenko.session.model;

import com.lysachenko.common.Symbol;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;

@Embeddable
public record MoveRecord(
    @Enumerated(EnumType.STRING) Symbol player,
    int position,
    Instant timestamp
) {

}
