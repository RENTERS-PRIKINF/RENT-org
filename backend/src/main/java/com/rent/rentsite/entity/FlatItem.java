package com.rent.rentsite.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "flat_items")
@Getter
@Setter
@NoArgsConstructor
public class FlatItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "item_id")
    private Long itemId;

    @Column(name = "flat_id", nullable = false)
    private Long flatId;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "condition", nullable = false, columnDefinition = "text")
    private String condition;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "replacement_required", nullable = false)
    private Boolean replacementRequired = false;
}
