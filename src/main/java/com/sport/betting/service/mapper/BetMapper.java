package com.sport.betting.service.mapper;

import com.sport.betting.api.dto.BetCreateDto;
import com.sport.betting.api.dto.BetSettlementEvent;
import com.sport.betting.api.dto.EventOutcomeDto;
import com.sport.betting.repository.entity.Bet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BetMapper {

    @Mapping(target = "betId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Bet toEntity(BetCreateDto dto);

    @Mapping(source = "bet.betId", target = "betId")
    @Mapping(source = "bet.userId", target = "userId")
    @Mapping(source = "bet.eventId", target = "eventId")
    @Mapping(source = "outcome.eventName", target = "eventName")
    @Mapping(source = "bet.eventMarketId", target = "eventMarketId")
    @Mapping(source = "bet.eventWinnerId", target = "betWinnerId")
    @Mapping(source = "outcome.eventWinnerId", target = "eventWinnerId")
    @Mapping(source = "bet.betAmount", target = "betAmount")
    BetSettlementEvent toSettlement(Bet bet, EventOutcomeDto outcome);
}
