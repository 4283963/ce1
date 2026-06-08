package com.coffee.service;

import com.coffee.dto.CreateOrderRequest;
import com.coffee.dto.OrderResponse;

import java.util.List;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request);

    OrderResponse getOrderByPickupCode(String pickupCode);

    OrderResponse getOrderById(Long id);

    List<OrderResponse> getPendingOrders();

    List<OrderResponse> getActiveOrders();

    List<OrderResponse> getAllOrders();

    OrderResponse startMaking(Long orderId);

    OrderResponse completeOrder(Long orderId);
}
