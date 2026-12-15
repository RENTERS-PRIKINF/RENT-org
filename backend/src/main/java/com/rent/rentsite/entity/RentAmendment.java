package com.rent.rentsite.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "rent_amendments")
@Getter
@Setter
@NoArgsConstructor
public class RentAmendment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "amendment_id")
    private Long amendmentId;

    @Column(name = "rent_id", nullable = false)
    private Long rentId;

    @Column(name = "contract_id")
    private Long contractId;

    @Column(name = "change_date", nullable = false)
    private LocalDateTime changeDate;

    @Column(name = "description", columnDefinition = "text")
    private String description;
}