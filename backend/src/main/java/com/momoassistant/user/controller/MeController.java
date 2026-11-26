package com.momoassistant.user.controller;

import java.time.LocalDate;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UserRepository users;
    private final AppClock clock;

    public record MeResponse(long id, String email, String displayName, boolean demo, LocalDate today, boolean simulated) {}

    @GetMapping
    public MeResponse me() {
        long id = CurrentUser.id();
        var u = users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        return new MeResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.isDemo(),
                clock.today(id), u.getSimulatedToday() != null);
    }
}
