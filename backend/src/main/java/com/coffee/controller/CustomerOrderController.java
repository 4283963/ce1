package com.coffee.controller;

import com.coffee.dto.ApiResponse;
import com.coffee.dto.CreateOrderRequest;
import com.coffee.dto.OrderResponse;
import com.coffee.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
@Validated
public class CustomerOrderController {

    private final OrderService orderService;

    @PostMapping("/orders")
    public ApiResponse<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse order = orderService.createOrder(request);
        return ApiResponse.success(order);
    }

    @GetMapping("/orders/{pickupCode}")
    public ApiResponse<OrderResponse> getOrder(@PathVariable String pickupCode) {
        OrderResponse order = orderService.getOrderByPickupCode(pickupCode);
        return ApiResponse.success(order);
    }
}
