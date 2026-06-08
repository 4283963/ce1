package com.coffee.controller;

import com.coffee.dto.ApiResponse;
import com.coffee.dto.OrderResponse;
import com.coffee.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/kitchen")
@RequiredArgsConstructor
public class KitchenOrderController {

    private final OrderService orderService;

    @GetMapping("/orders")
    public ApiResponse<List<OrderResponse>> getActiveOrders() {
        List<OrderResponse> orders = orderService.getActiveOrders();
        return ApiResponse.success(orders);
    }

    @GetMapping("/orders/pending")
    public ApiResponse<List<OrderResponse>> getPendingOrders() {
        List<OrderResponse> orders = orderService.getPendingOrders();
        return ApiResponse.success(orders);
    }

    @GetMapping("/orders/all")
    public ApiResponse<List<OrderResponse>> getAllOrders() {
        List<OrderResponse> orders = orderService.getAllOrders();
        return ApiResponse.success(orders);
    }

    @PutMapping("/orders/{id}/start")
    public ApiResponse<OrderResponse> startMaking(@PathVariable Long id) {
        OrderResponse order = orderService.startMaking(id);
        return ApiResponse.success(order);
    }

    @PutMapping("/orders/{id}/complete")
    public ApiResponse<OrderResponse> completeOrder(@PathVariable Long id) {
        OrderResponse order = orderService.completeOrder(id);
        return ApiResponse.success(order);
    }
}
