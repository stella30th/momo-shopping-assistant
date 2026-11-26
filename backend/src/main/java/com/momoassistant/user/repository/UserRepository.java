package com.momoassistant.user.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.momoassistant.user.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("select u.simulatedToday from User u where u.id = :id and u.simulatedToday is not null")
    Optional<LocalDate> findSimulatedToday(Long id);
}
