package com.sport.betting.api.handler;

import com.sport.betting.api.dto.BetSettlementEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RocketMQMessageListener(
        topic = "${app.rocketmq-topics.bet-settlements}",
        consumerGroup = "betting-service-settlement"
)
public class BetSettlementListener implements RocketMQListener<BetSettlementEvent> {

    @Override
    public void onMessage(BetSettlementEvent event) {
        log.debug("Received bet settlement: betId={}, eventId={}", event.betId(), event.eventId());
        if (event.betWinnerId().equals(event.eventWinnerId())) {
            log.debug("Bet {} settled: WON (betWinnerId={}, eventWinnerId={})", event.betId(), event.betWinnerId(), event.eventWinnerId());
        } else {
            log.debug("Bet {} settled: LOST (betWinnerId={}, eventWinnerId={})", event.betId(), event.betWinnerId(), event.eventWinnerId());
        }
    }
}
