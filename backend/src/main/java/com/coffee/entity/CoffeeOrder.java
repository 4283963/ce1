package com.coffee.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "coffee_order")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CoffeeOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String orderNo;

    @Column(nullable = false)
    private String pickupCode;

    @Column(nullable = false)
    private String coffeeType;

    @Column(nullable = false)
    private Boolean iced;

    @Column(nullable = false)
    private Boolean lessSugar;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Column(nullable = false)
    private Double price;

    @Column(length = 500)
    private String remark;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    public enum OrderStatus {
        PENDING,
        MAKING,
        COMPLETED
    }
}
