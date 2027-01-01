package com.rent.rentsite.entity;

import com.rent.rentsite.entity.enums.RentPeriod;
import com.rent.rentsite.entity.enums.RentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "rents")
@Getter
@Setter
@NoArgsConstructor
public class Rent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rent_id")
    private Long rentId;

    @Column(name = "flat_id", nullable = false)
    private Long flatId;

    @Column(name = "tenant_id")
    private Long tenantId;

    @Column(name = "contract_id")
    private Long contractId;

    @Column(name = "handover_act_id")
    private Long handoverActId;

    @Column(name = "return_act_id")
    private Long returnActId;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    @Column(name = "rent_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal rentAmount;

    @Column(name = "deposit_amount", precision = 15, scale = 2)
    private BigDecimal depositAmount;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false)
    private RentStatus status = RentStatus.pending;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "rent_period", nullable = false)
    private RentPeriod rentPeriod;

    @Column(name = "invite_code_hash", length = 64, unique = true)
    private String inviteCodeHash;

    @Column(name = "invite_expires_at")
    private Instant inviteExpiresAt;
}