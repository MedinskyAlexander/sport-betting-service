package com.sport.betting.api;

import com.sport.betting.api.dto.BetCreateDto;
import com.sport.betting.repository.entity.Bet;
import com.sport.betting.service.BetService;
import com.sport.betting.service.mapper.BetMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bets")
@RequiredArgsConstructor
@Slf4j
public class BetController {

    private final BetService betService;
    private final BetMapper betMapper;

    @PostMapping
    public Bet placeBet(@Valid @RequestBody BetCreateDto dto) {
        log.debug("Received place bet request: eventId={}", dto.eventId());
        return betService.save(betMapper.toEntity(dto));
    }
}
