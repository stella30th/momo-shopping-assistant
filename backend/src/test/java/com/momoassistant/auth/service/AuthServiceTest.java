package com.momoassistant.auth.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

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
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        tokens = mock(TokenService.class);
        AppProperties props = new AppProperties(null, null, null, null, null, new AppProperties.Demo(DEMO_EMAIL, true));
        auth = new AuthService(users, mock(PasswordEncoder.class), tokens, props, mock(ApplicationEventPublisher.class));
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
