package com.momoassistant.ingestion.domain;

import java.time.LocalDate;

import org.hibernate.annotations.ColumnTransformer;

import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "receipts")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Receipt extends BaseEntity {

    public enum Status { PENDING, PARSED, CONFIRMED, FAILED }

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "image_path", nullable = false)
    private String imagePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    private String merchant;

    @Column(name = "purchased_on")
    private LocalDate purchasedOn;

    @Column(name = "total_amount")
    private Long totalAmount;

    /** Raw AI output kept for debugging and demo transparency. */
    @Column(name = "ai_raw_json", columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String aiRawJson;

    public Receipt(Long userId, String imagePath) {
        this.userId = userId;
        this.imagePath = imagePath;
    }
}
