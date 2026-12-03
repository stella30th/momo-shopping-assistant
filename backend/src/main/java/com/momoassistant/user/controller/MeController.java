package com.momoassistant.user.controller;

import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.common.money.Vnd;
import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.user.domain.User;
import com.momoassistant.user.repository.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UserRepository users;
    private final AppClock clock;

    public record MeResponse(long id, String email, String displayName, boolean demo, long openingBalance, LocalDate today,
            boolean simulated) {}

    /** The balance the user already had before the first transaction they record (whole VND, 0 or more). */
    public record UpdateMeRequest(
            @NotNull(message = "Vui lòng nhập số dư") @PositiveOrZero(message = Vnd.MSG_NOT_NEGATIVE)
            @Max(value = Vnd.MAX_AMOUNT, message = Vnd.MSG_MAX) Long openingBalance) {}

    @GetMapping
    public MeResponse me() {
        return toResponse(load(CurrentUser.id()));
    }

    @PatchMapping
    @Transactional
    public MeResponse update(@Valid @RequestBody UpdateMeRequest req) {
        User u = load(CurrentUser.id());
        // The demo account is shared and reloaded from the sample persona on every login, so a change would be lost or leak.
        if (u.isDemo()) {
            throw new BusinessException("DEMO_READONLY", "Tài khoản demo không thể thay đổi số dư", HttpStatus.FORBIDDEN);
        }
        u.setOpeningBalance(req.openingBalance());
        return toResponse(u);
    }

    private User load(long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    private MeResponse toResponse(User u) {
        return new MeResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.isDemo(), u.getOpeningBalance(),
                clock.today(u.getId()), u.getSimulatedToday() != null);
    }
}
