package com.sport.betting.api.handler;

import com.sport.betting.api.dto.EventOutcomeDto;
import com.sport.betting.service.BetService;
import com.sport.betting.service.BetSettlementClient;
import com.sport.betting.service.mapper.BetMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventOutcomeListener {

    private final BetService betService;
    private final BetSettlementClient betSettlementClient;
    private final BetMapper betMapper;

    @KafkaListener(
            topics = "${app.kafka-topics.event-outcomes}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onEventOutcome(EventOutcomeDto event) {
        log.debug("Received event outcome: eventId={}", event.eventId());
        var bets = betService.findByEventId(event.eventId());
        if (bets.isEmpty()) {
            log.warn("No bets found for eventId={}", event.eventId());
            return;
        }
        bets.forEach(bet -> betSettlementClient.send(betMapper.toSettlement(bet, event)));
    }
}
