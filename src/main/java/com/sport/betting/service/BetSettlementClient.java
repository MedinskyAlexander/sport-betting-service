package com.sport.betting.service;

import com.sport.betting.api.dto.BetSettlementEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class BetSettlementClient {

    private final RocketMQTemplate rocketMQTemplate;

    @Value("${app.rocketmq-topics.bet-settlements}")
    private String topic;

    public void send(BetSettlementEvent event) {
        log.debug("Sending bet settlement: betId={}, eventId={}", event.betId(), event.eventId());
        rocketMQTemplate.convertAndSend(topic, event);
    }
}
