package com.sport.betting.api.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sport.betting.api.dto.EventOutcomeDto;
import lombok.SneakyThrows;
import org.apache.kafka.common.serialization.Deserializer;
import org.springframework.kafka.support.JacksonUtils;

public class EventOutcomeMessageDeserializer implements Deserializer<EventOutcomeDto> {

    private static final ObjectMapper MAPPER = JacksonUtils.enhancedObjectMapper();

    @Override
    @SneakyThrows
    public EventOutcomeDto deserialize(String topic, byte[] data) {
        return MAPPER.readValue(data, EventOutcomeDto.class);
    }
}
