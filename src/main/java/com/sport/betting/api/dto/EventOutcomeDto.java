package com.sport.betting.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EventOutcomeDto(
        @NotNull Long eventId,
        @NotBlank String eventName,
        @NotNull Long eventWinnerId
) {}
