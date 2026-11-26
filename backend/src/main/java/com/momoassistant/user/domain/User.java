package com.momoassistant.user.domain;

import java.time.LocalDate;

import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "opening_balance", nullable = false)
    private long openingBalance;

    /** Time-travel demo: when set, AppClock uses this as "today". */
    @Column(name = "simulated_today")
    private LocalDate simulatedToday;

    @Column(name = "is_demo", nullable = false)
    private boolean demo;

    public User(String email, String passwordHash, String displayName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
    }
}
