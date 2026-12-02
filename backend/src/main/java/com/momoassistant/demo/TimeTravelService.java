package com.momoassistant.demo;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.demo.persona.PersonaData;
import com.momoassistant.scheduler.DailyJobService;
import com.momoassistant.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/** Virtual clock controls (spec 3): jump forward and replay the daily job for every skipped day. */
@Service
@RequiredArgsConstructor
public class TimeTravelService {

    public static final int MAX_DAYS = 366;

    private final UserRepository users;
    private final AppClock clock;
    private final DailyJobService job;
    private final TransactionTemplate tx;

    public record Result(LocalDate today, boolean simulated, int newNotifications) {}

    public Result travel(long userId, int days) {
        LocalDate from = clock.today(userId);
        LocalDate to = from.plusDays(days);
        setSimulatedToday(userId, to);
        int created = job.runRange(userId, from, to);
        return new Result(to, true, created);
    }

    /**
     * Back to the starting date: the real date, or for the demo account the sample data's own date (the data ends
     * there, so the real date would be meaningless). Data created while "in the future" stays as is.
     */
    public Result reset(long userId) {
        boolean demo = users.findById(userId).map(u -> u.isDemo()).orElse(false);
        LocalDate today = demo ? PersonaData.TODAY : clock.realToday();
        setSimulatedToday(userId, demo ? today : null);
        int created = job.runDay(userId, today);
        return new Result(today, demo, created);
    }

    private void setSimulatedToday(long userId, LocalDate date) {
        tx.executeWithoutResult(s -> users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"))
                .setSimulatedToday(date));
    }
}
