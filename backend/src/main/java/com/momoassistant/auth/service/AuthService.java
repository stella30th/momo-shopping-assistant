package com.momoassistant.auth.service;

import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.auth.dto.AuthDtos.AuthResponse;
import com.momoassistant.auth.dto.AuthDtos.LoginRequest;
import com.momoassistant.auth.dto.AuthDtos.RegisterRequest;
import com.momoassistant.auth.dto.AuthDtos.UserInfo;
import com.momoassistant.common.config.AppProperties;
import com.momoassistant.common.security.TokenService;
import com.momoassistant.common.web.BusinessException;
import com.momoassistant.demo.DemoAccountOpened;
import com.momoassistant.user.domain.User;
import com.momoassistant.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final AppProperties props;
    private final ApplicationEventPublisher events;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        // The demo address is reserved, otherwise demo login could hand out a real user's token.
        if (req.email().equalsIgnoreCase(props.demo().email()) || users.existsByEmailIgnoreCase(req.email())) {
            throw new BusinessException("EMAIL_TAKEN", "Email đã được sử dụng", HttpStatus.CONFLICT);
        }
        User user;
        try {
            // The ids are IDENTITY, so this inserts right away. Two people registering the same address at the same
            // moment both pass the check above; the unique index lets one in, and the other is told so here (not a 500).
            user = users.save(new User(req.email().toLowerCase(), passwordEncoder.encode(req.password()), req.displayName()));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("EMAIL_TAKEN", "Email đã được sử dụng", HttpStatus.CONFLICT);
        }
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmailIgnoreCase(req.email())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BusinessException("BAD_CREDENTIALS", "Sai email hoặc mật khẩu", HttpStatus.UNAUTHORIZED));
        return toResponse(user);
    }

    /** Logs into the shared demo account. The demo module listens for {@link DemoAccountOpened} and loads the sample data. */
    @Transactional
    public AuthResponse demo() {
        var existing = users.findByEmailIgnoreCase(props.demo().email());
        User user = existing.orElseGet(() -> {
            User u = new User(props.demo().email(), passwordEncoder.encode(UUID.randomUUID().toString()), "Linh (demo)");
            u.setDemo(true);
            return users.save(u);
        });
        if (!user.isDemo()) {
            throw new BusinessException("DEMO_UNAVAILABLE", "Tài khoản demo không khả dụng", HttpStatus.CONFLICT);
        }
        events.publishEvent(new DemoAccountOpened(user.getId(), existing.isEmpty()));
        return toResponse(user);
    }

    private AuthResponse toResponse(User u) {
        return new AuthResponse(
                tokens.issue(u.getId(), u.getEmail()),
                new UserInfo(u.getId(), u.getEmail(), u.getDisplayName(), u.isDemo()));
    }
}
