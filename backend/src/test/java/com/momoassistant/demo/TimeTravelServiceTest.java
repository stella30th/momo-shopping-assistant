package com.momoassistant.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.momoassistant.common.time.AppClock;
import com.momoassistant.demo.TimeTravelService.Result;
import com.momoassistant.scheduler.DailyJobService;
import com.momoassistant.user.domain.User;
import com.momoassistant.user.repository.UserRepository;

/** The clock only ever stands on a day whose data and daily job are both saved. */
class TimeTravelServiceTest {

    private static final long USER = 7;
    private static final LocalDate DEC_2 = LocalDate.of(2026, 12, 2);

    private User user;
    private UserRepository users;
    private DailyJobService job;
    private DemoDayGenerator generator;
    private TimeTravelService service;

    /** Days whose generation and job were both completed, in order, like rows in the database. */
    private final List<LocalDate> generated = new ArrayList<>();
    private final List<LocalDate> jobRuns = new ArrayList<>();

    @BeforeEach
    void setUp() {
        user = new User("demo@momo.local", "x", "Linh");
        user.setDemo(true);
        user.setSimulatedToday(DEC_2);

        users = mock(UserRepository.class);
        when(users.findById(anyLong())).thenReturn(Optional.of(user));

        AppClock clock = mock(AppClock.class);
        when(clock.today(anyLong())).thenAnswer(i -> user.getSimulatedToday());

        job = mock(DailyJobService.class);
        when(job.runDay(anyLong(), any())).thenAnswer(i -> {
            jobRuns.add(i.getArgument(1));
            return 1;
        });

        generator = mock(DemoDayGenerator.class);
        when(generator.generate(any(), any())).thenAnswer(i -> {
            generated.add(i.getArgument(1));
            return 3;
        });

        // No real database here: the template just runs the callback. A failed day is undone by hand in the
        // tests below (the clock is only moved last, so there is nothing of it to undo).
        TransactionTemplate tx = mock(TransactionTemplate.class);
        when(tx.execute(any())).thenAnswer(i -> ((TransactionCallback<?>) i.getArgument(0)).doInTransaction(null));

        service = new TimeTravelService(users, clock, job, generator, tx);
    }

    private static LocalDate dec(int day) {
        return LocalDate.of(2026, 12, day);
    }

    @Test
    void aTripFillsAndRunsEachDayInOrderAndEndsOnTheTarget() {
        Result r = service.travel(USER, 7);

        assertEquals(dec(9), r.today());
        assertEquals(dec(9), user.getSimulatedToday());
        assertEquals(List.of(dec(3), dec(4), dec(5), dec(6), dec(7), dec(8), dec(9)), generated);
        assertEquals(generated, jobRuns);
        assertEquals(7 * 3, r.generatedTransactions());
        assertEquals(7, r.newNotifications());
    }

    @Test
    void theClockMovesOnlyAfterTheDayIsComplete() {
        doAnswer(i -> {
            // while the day is being processed the clock is still on the day before it
            assertEquals(dec(2), user.getSimulatedToday());
            return 0;
        }).when(job).runDay(anyLong(), eq(dec(3)));
        service.travel(USER, 1);
        assertEquals(dec(3), user.getSimulatedToday());
    }

    @Test
    void aDayThatFailsInTheGeneratorLeavesTheClockOnTheLastCompleteDay() {
        doThrow(new IllegalStateException("db down")).when(generator).generate(any(), eq(dec(6)));

        assertThrows(IllegalStateException.class, () -> service.travel(USER, 7));

        assertEquals(dec(5), user.getSimulatedToday());
        assertEquals(List.of(dec(3), dec(4), dec(5)), jobRuns);
    }

    @Test
    void aDayThatFailsInTheDailyJobLeavesTheClockOnTheLastCompleteDay() {
        doThrow(new IllegalStateException("db down")).when(job).runDay(anyLong(), eq(dec(6)));

        assertThrows(IllegalStateException.class, () -> service.travel(USER, 7));

        assertEquals(dec(5), user.getSimulatedToday());
    }

    @Test
    void theNextTripCarriesOnWithTheDayThatFailedAndNothingBefore() {
        doThrow(new IllegalStateException("db down")).when(generator).generate(any(), eq(dec(6)));
        assertThrows(IllegalStateException.class, () -> service.travel(USER, 7)); // wanted 9 Dec, stopped on 5 Dec
        generated.clear();
        jobRuns.clear();
        doAnswer(i -> {
            generated.add(dec(6));
            return 3;
        }).when(generator).generate(any(), eq(dec(6)));

        Result r = service.travel(USER, 4); // 5 Dec + 4

        assertEquals(dec(9), r.today());
        assertEquals(dec(9), user.getSimulatedToday());
        assertEquals(List.of(dec(6), dec(7), dec(8), dec(9)), generated);
        assertEquals(List.of(dec(6), dec(7), dec(8), dec(9)), jobRuns);
    }

    @Test
    void everyDayIsProcessedExactlyOnceAcrossARetriedTrip() {
        doThrow(new IllegalStateException("db down")).when(generator).generate(any(), eq(dec(6)));
        assertThrows(IllegalStateException.class, () -> service.travel(USER, 7));
        doReturn(3).when(generator).generate(any(), eq(dec(6)));

        service.travel(USER, 4); // to 9 Dec

        for (int d = 3; d <= 5; d++) {
            verify(job, times(1)).runDay(USER, dec(d));
            verify(generator, times(1)).generate(user, dec(d));
        }
        verify(job, times(1)).runDay(USER, dec(6));
        verify(job, times(1)).runDay(USER, dec(9));
    }

    @Test
    void repeatingTheSameTripFromTheSameStartingDateIsLeftToTheGeneratorToDeduplicate() {
        // "Về ngày gốc" puts the clock back; the service replays the days and the generator adds only what is missing
        service.travel(USER, 3);
        user.setSimulatedToday(DEC_2);
        generated.clear();
        doReturn(0).when(generator).generate(any(), any());

        Result r = service.travel(USER, 3);

        assertEquals(dec(5), r.today());
        assertEquals(0, r.generatedTransactions());
        verify(generator, times(2)).generate(user, dec(3));
    }

    @Test
    void aTripOfZeroDaysDoesNothing() {
        Result r = service.travel(USER, 0);
        assertEquals(DEC_2, r.today());
        verify(job, never()).runDay(anyLong(), any());
        verify(generator, never()).generate(any(), any());
    }

    @Test
    void anAccountThatIsNotTheDemoOneIsStillAskedAndTheGeneratorAddsNothing() {
        user.setDemo(false);
        doAnswer(i -> ((User) i.getArgument(0)).isDemo() ? 3 : 0).when(generator).generate(any(), any());

        Result r = service.travel(USER, 5);

        assertEquals(0, r.generatedTransactions());
        assertEquals(dec(7), user.getSimulatedToday());
    }
}
