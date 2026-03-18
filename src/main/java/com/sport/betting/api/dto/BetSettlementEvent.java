package com.sport.betting.api.dto;

import java.math.BigDecimal;

public record BetSettlementEvent(
        Long betId,
        Long userId,
        Long eventId,
        String eventName,
        Long eventMarketId,
        Long betWinnerId,
        Long eventWinnerId,
        BigDecimal betAmount
) {}
