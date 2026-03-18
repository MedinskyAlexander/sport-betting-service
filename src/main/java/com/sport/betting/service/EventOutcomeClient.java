package com.sport.betting.service;

import com.sport.betting.api.dto.EventOutcomeDto;
import com.sport.betting.service.mapper.EventOutcomeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventOutcomeClient {

    private final EventOutcomeMapper mapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka-topics.event-outcomes}")
    private String topic;

    public void publish(EventOutcomeDto dto) {
        log.debug("Publishing event outcome: eventId={}", dto.eventId());
        kafkaTemplate.send(topic, mapper.toMessage(dto));
    }
}
