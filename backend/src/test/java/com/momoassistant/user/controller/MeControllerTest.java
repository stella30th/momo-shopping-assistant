package com.momoassistant.user.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import com.momoassistant.common.time.AppClock;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.user.controller.MeController.UpdateMeRequest;
import com.momoassistant.user.domain.User;
import com.momoassistant.user.repository.UserRepository;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class MeControllerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    private UserRepository users;
    private MeController controller;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        AppClock clock = mock(AppClock.class);
        when(clock.today(anyLong())).thenReturn(TODAY);
        controller = new MeController(users, clock);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private User signedIn(boolean demo) {
        User u = new User("linh@gmail.com", "hash", "Linh");
        u.setDemo(demo);
        ReflectionTestUtils.setField(u, "id", 7L);
        when(users.findById(7L)).thenReturn(Optional.of(u));
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("7").issuedAt(Instant.now()).build();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(jwt, null));
        return u;
    }

    @Test
    void newAccountStartsWithZeroBalance() {
        signedIn(false);
        assertThat(controller.me().openingBalance()).isZero();
    }

    @Test
    void savesTheOpeningBalanceAndReturnsIt() {
        User u = signedIn(false);

        var res = controller.update(new UpdateMeRequest(5_000_000L));

        assertThat(u.getOpeningBalance()).isEqualTo(5_000_000L);
        assertThat(res.openingBalance()).isEqualTo(5_000_000L);
        assertThat(res.today()).isEqualTo(TODAY);
    }

    @Test
    void theDemoAccountCannotChangeItsBalance() {
        User u = signedIn(true);

        assertThatThrownBy(() -> controller.update(new UpdateMeRequest(5_000_000L)))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.code()).isEqualTo("DEMO_READONLY");
                    assertThat(e.status()).isEqualTo(HttpStatus.FORBIDDEN);
                });
        assertThat(u.getOpeningBalance()).isZero();
    }

    @Test
    void failsForAnUnknownUser() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("99").issuedAt(Instant.now()).build();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(jwt, null));
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.update(new UpdateMeRequest(1L))).isInstanceOf(NotFoundException.class);
    }

    @Test
    void validationAcceptsZeroAndTheCapButNothingElse() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator v = factory.getValidator();
            assertThat(v.validate(new UpdateMeRequest(0L))).isEmpty();
            assertThat(v.validate(new UpdateMeRequest(10_000_000_000L))).isEmpty();
            assertThat(v.validate(new UpdateMeRequest(-1L))).hasSize(1);
            assertThat(v.validate(new UpdateMeRequest(10_000_000_001L))).hasSize(1);
            assertThat(v.validate(new UpdateMeRequest(null))).hasSize(1);
        }
    }
}
