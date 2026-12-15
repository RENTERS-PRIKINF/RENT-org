package com.rent.rentsite.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "meter_readings")
@Getter
@Setter
@NoArgsConstructor
public class MeterReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reading_id")
    private Long readingId;

    @Column(name = "meter_id", nullable = false)
    private Long meterId;

    @Column(name = "reading_date", nullable = false)
    private LocalDateTime readingDate;

    @Column(name = "value", nullable = false, precision = 15, scale = 3)
    private BigDecimal value;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "entered_by", nullable = false)
    private Long enteredBy;
}