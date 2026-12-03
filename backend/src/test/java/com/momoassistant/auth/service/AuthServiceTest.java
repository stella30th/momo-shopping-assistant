package com.momoassistant.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.momoassistant.auth.dto.AuthDtos.AuthResponse;
import com.momoassistant.auth.dto.AuthDtos.RegisterRequest;
import com.momoassistant.common.config.AppProperties;
import com.momoassistant.common.security.TokenService;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.user.domain.User;
import com.momoassistant.user.repository.UserRepository;

class AuthServiceTest {

    private static final String DEMO_EMAIL = "demo@momo.local";

    private UserRepository users;
    private TokenService tokens;
    private PasswordEncoder encoder;
    private ApplicationEventPublisher events;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        tokens = mock(TokenService.class);
        AppProperties props = new AppProperties(null, null, null, null, null, new AppProperties.Demo(DEMO_EMAIL, true));
        encoder = mock(PasswordEncoder.class);
        events = mock(ApplicationEventPublisher.class);
        auth = new AuthService(users, encoder, tokens, props, events);
    }

    @Test
    void registerCreatesAnEmptyAccountAndSignsItIn() {
        when(users.existsByEmailIgnoreCase("Linh@Gmail.com")).thenReturn(false);
        when(encoder.encode("matkhau123")).thenReturn("hashed");
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 7L);
            return u;
        });
        when(tokens.issue(7L, "linh@gmail.com")).thenReturn("jwt-moi");

        AuthResponse res = auth.register(new RegisterRequest("Linh@Gmail.com", "matkhau123", "Linh"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("linh@gmail.com");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(saved.getValue().getDisplayName()).isEqualTo("Linh");
        assertThat(saved.getValue().isDemo()).isFalse();
        assertThat(saved.getValue().getOpeningBalance()).isZero();
        assertThat(res.accessToken()).isEqualTo("jwt-moi");
        assertThat(res.user().email()).isEqualTo("linh@gmail.com");
        assertThat(res.user().demo()).isFalse();
        // No sample data: only the demo account publishes an event that loads it.
        verifyNoInteractions(events);
    }

    @Test
    void registerRejectsAnEmailThatIsAlreadyUsed() {
        when(users.existsByEmailIgnoreCase("linh@gmail.com")).thenReturn(true);

        assertThatThrownBy(() -> auth.register(new RegisterRequest("linh@gmail.com", "matkhau123", "Linh")))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.code()).isEqualTo("EMAIL_TAKEN");
                    assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT);
                });
        verify(users, never()).save(any());
        verify(tokens, never()).issue(any(Long.class), any());
    }

    @Test
    void registerTellsTheSecondOfTwoSimultaneousSignUpsThatTheEmailIsTaken() {
        // Both pass the existence check; the database's unique index refuses the second insert.
        when(users.existsByEmailIgnoreCase("linh@gmail.com")).thenReturn(false);
        when(users.save(any(User.class))).thenThrow(new DataIntegrityViolationException("users_email_key"));

        assertThatThrownBy(() -> auth.register(new RegisterRequest("linh@gmail.com", "matkhau123", "Linh")))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.code()).isEqualTo("EMAIL_TAKEN");
                    assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT);
                });
        verify(tokens, never()).issue(any(Long.class), any());
    }

    @Test
    void registerRejectsTheReservedDemoAddress() {
        assertThatThrownBy(() -> auth.register(new RegisterRequest("Demo@MoMo.local", "password123", "X")))
                .isInstanceOf(BusinessException.class);
        verify(users, never()).save(any());
    }

    @Test
    void demoLoginRefusesAnAccountThatIsNotMarkedDemo() {
        when(users.findByEmailIgnoreCase(DEMO_EMAIL)).thenReturn(Optional.of(new User(DEMO_EMAIL, "hash", "Someone")));

        assertThatThrownBy(auth::demo).isInstanceOf(BusinessException.class);
        verify(tokens, never()).issue(any(Long.class), any());
    }
}
