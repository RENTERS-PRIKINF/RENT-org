package com.rent.rentsite.entity;

import com.rent.rentsite.entity.enums.MeterType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "meters")
@Getter
@Setter
@NoArgsConstructor
public class Meter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "meter_id")
    private Long meterId;

    @Column(name = "flat_id", nullable = false)
    private Long flatId;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "meter_type", nullable = false)
    private MeterType meterType;

    @Column(name = "serial_number", nullable = false, unique = true, length = 100)
    private String serialNumber;

    @Column(name = "verification_date")
    private LocalDateTime verificationDate;
}