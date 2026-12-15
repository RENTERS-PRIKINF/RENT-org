package com.rent.rentsite.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "landlords")
@Getter
@Setter
@NoArgsConstructor
public class Landlord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "landlord_id")
    private Long landlordId;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "company_name", length = 255)
    private String companyName;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    public Landlord(Long userId, String companyName, String notes) {
        this.userId = userId;
        this.companyName = companyName;
        this.notes = notes;
    }
}