package com.coffee.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class OrderResponse {

    private Long id;
    private String orderNo;
    private String pickupCode;
    private String coffeeType;
    private Boolean iced;
    private Boolean lessSugar;
    private String status;
    private Double price;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
}
