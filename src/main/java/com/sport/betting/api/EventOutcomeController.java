package com.sport.betting.api;

import com.sport.betting.api.dto.EventOutcomeDto;
import com.sport.betting.service.EventOutcomeClient;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/events")
@RequiredArgsConstructor
@Slf4j
public class EventOutcomeController {

    private final EventOutcomeClient eventOutcomeClient;

    @PostMapping("/outcome")
    public void publishOutcome(@Valid @RequestBody EventOutcomeDto dto) {
        log.debug("Received event outcome request: eventId={}", dto.eventId());
        eventOutcomeClient.publish(dto);
    }
}
