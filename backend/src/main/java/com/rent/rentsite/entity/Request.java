package com.rent.rentsite.entity;

import com.rent.rentsite.converter.RequestStatusConverter;
import com.rent.rentsite.entity.enums.RequestStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "requests")
@Getter
@Setter
@NoArgsConstructor
public class Request {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id")
    private Long requestId;

    @Column(name = "flat_id", nullable = false)
    private Long flatId;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Convert(converter = RequestStatusConverter.class)
    @ColumnTransformer(
        read = "CAST(status AS text)",
        write = "CAST(? AS request_status)"
    )
    @Column(
        name = "status",
        nullable = false,
        columnDefinition = "request_status"
    )
    private RequestStatus status = RequestStatus.new_;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;
}
