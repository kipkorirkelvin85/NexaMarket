package com.example.backend.shipping;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "shipping_zones")
@Getter @Setter @NoArgsConstructor
public class ShippingZone {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 80) private String code;
    @Column(nullable = false, length = 160) private String name;
    @Column(nullable = false, length = 100) private String country;
    @Column(length = 120) private String city;
    @Column(nullable = false) private int priority = 100;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false) private Instant updatedAt;
}
