package com.momoassistant.common.time;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

import com.momoassistant.common.config.AppProperties;
import com.momoassistant.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/**
 * Single source of "today" for all business logic.
 * Returns the user's simulated date (time-travel demo) when set, otherwise the real date.
 * Never call LocalDate.now() directly in services.
 */
@Component
@RequiredArgsConstructor
public class AppClock {

    private final UserRepository users;
    private final AppProperties props;

    public LocalDate realToday() {
        return LocalDate.now(Clock.system(props.zone()));
    }

    public LocalDate today(long userId) {
        return users.findSimulatedToday(userId).orElseGet(this::realToday);
    }
}
