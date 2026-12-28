package com.ibrahimahmads.github.vbooth.scheduller;

import com.ibrahimahmads.github.vbooth.service.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventScheduler {
    private final EventService eventService;

    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void markYesterdayEventsAsCompleted() {
        eventService.completeEvent(LocalDate.now());
    }
}
