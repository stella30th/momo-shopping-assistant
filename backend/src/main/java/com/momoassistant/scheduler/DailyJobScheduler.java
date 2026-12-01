package com.momoassistant.scheduler;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.momoassistant.common.time.AppClock;
import com.momoassistant.user.domain.User;
import com.momoassistant.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Cron trigger for the daily job: 06:00 every day, plus once at startup to catch up after downtime. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DailyJobScheduler {

    private final UserRepository users;
    private final AppClock clock;
    private final DailyJobService job;

    @Scheduled(cron = "${app.daily-job.cron:0 0 6 * * *}", zone = "${app.zone}")
    public void daily() {
        runAll();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        runAll();
    }

    void runAll() {
        int created = 0;
        for (User u : users.findAll()) {
            try {
                created += job.runDay(u.getId(), clock.today(u.getId()));
            } catch (RuntimeException e) {
                log.error("Daily job failed for user {}", u.getId(), e);
            }
        }
        log.info("Daily job done, {} new notifications", created);
    }
}
