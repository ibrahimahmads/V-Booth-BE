package com.ibrahimahmads.github.vbooth.scheduller;

import com.ibrahimahmads.github.vbooth.service.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventScheduler {
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
    private final EventService eventService;

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Jakarta")
    public void markYesterdayEventsAsCompleted() {
        LocalDate today = LocalDate.now(ZONE);
        int completeEvent = eventService.completeEvent(today.minusDays(1));
        int archiveEvent = eventService.archivedExpiredEvent(today);
        log.info("Scheduler event: {} diselesaikan, {} diarsipkan",completeEvent,archiveEvent);
    }
}
