package com.sport.betting.service;

import com.sport.betting.repository.BetRepository;
import com.sport.betting.repository.entity.Bet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BetService {

    private final BetRepository betRepository;

    @Transactional
    public Bet save(Bet bet) {
        return betRepository.save(bet);
    }

    @Transactional(readOnly = true)
    public List<Bet> findByEventId(Long eventId) {
        return betRepository.findByEventId(eventId);
    }
}
