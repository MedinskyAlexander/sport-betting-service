package com.sport.betting.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record BetCreateDto(
        @NotNull Long userId,
        @NotNull Long eventId,
        @NotNull Long eventMarketId,
        @NotNull Long eventWinnerId,
        @NotNull @Positive BigDecimal betAmount
) {}
