package com.rent.rentsite.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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
    private LocalDate changeDate;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "changes", columnDefinition = "jsonb")
    private Map<String, Map<String, Object>> changes;
}
