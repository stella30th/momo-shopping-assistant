package com.momoassistant.demo;

import java.time.LocalDate;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.demo.persona.PersonaData;
import com.momoassistant.scheduler.DailyJobService;
import com.momoassistant.user.domain.User;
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
    private final DemoDayGenerator generator;
    private final TransactionTemplate tx;

    /** One trip at a time per user, so two overlapping requests cannot both fill the same days. */
    private final ConcurrentHashMap<Long, Object> trips = new ConcurrentHashMap<>();

    /**
     * @param newNotifications      notifications raised by the daily job on the skipped days
     * @param generatedTransactions transactions the demo account was given for those days (0 for any other account)
     */
    public record Result(LocalDate today, boolean simulated, int newNotifications, int generatedTransactions) {}

    public Result travel(long userId, int days) {
        synchronized (trips.computeIfAbsent(userId, id -> new Object())) {
            User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
            LocalDate from = clock.today(userId);
            LocalDate to = from.plusDays(days);
            setSimulatedToday(userId, to);

            // Only the demo account gets data for the days it skips. Anyone else's days hold what they recorded.
            AtomicInteger generated = new AtomicInteger();
            Consumer<LocalDate> fill = user.isDemo() ? day -> generated.addAndGet(generator.generate(user, day)) : day -> {};
            int created = job.runRange(userId, from, to, fill);
            return new Result(to, true, created, generated.get());
        }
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
        return new Result(today, demo, created, 0);
    }

    private void setSimulatedToday(long userId, LocalDate date) {
        tx.executeWithoutResult(s -> users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"))
                .setSimulatedToday(date));
    }
}
