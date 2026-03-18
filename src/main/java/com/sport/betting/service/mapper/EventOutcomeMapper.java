package com.sport.betting.service.mapper;

import com.sport.betting.api.dto.EventOutcomeDto;
import com.sport.betting.api.dto.EventOutcomeMessage;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface EventOutcomeMapper {

    EventOutcomeMessage toMessage(EventOutcomeDto dto);

}
