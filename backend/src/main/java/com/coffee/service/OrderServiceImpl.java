package com.coffee.service;

import com.coffee.dto.CreateOrderRequest;
import com.coffee.dto.OrderNotification;
import com.coffee.dto.OrderResponse;
import com.coffee.entity.CoffeeOrder;
import com.coffee.notification.SseNotificationManager;
import com.coffee.printer.LabelPrinterService;
import com.coffee.repository.OrderRepository;
import com.coffee.util.CharacterSafeUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final LabelPrinterService labelPrinterService;
    private final SseNotificationManager notificationManager;

    private static final Random RANDOM = new Random();

    private static final int MAX_REMARK_LENGTH = 200;

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        String orderNo = generateOrderNo();
        String pickupCode = generatePickupCode();

        double price = calculatePrice(request.getCoffeeType());

        String safeRemark = CharacterSafeUtil.safeRemark(request.getRemark(), MAX_REMARK_LENGTH);

        if (request.getRemark() != null && !request.getRemark().equals(safeRemark)) {
            log.info("备注内容已进行安全处理: orderNo={}", orderNo);
        }

        CoffeeOrder order = CoffeeOrder.builder()
                .orderNo(orderNo)
                .pickupCode(pickupCode)
                .coffeeType(request.getCoffeeType())
                .iced(request.getIced())
                .lessSugar(request.getLessSugar())
                .status(CoffeeOrder.OrderStatus.PENDING)
                .price(price)
                .remark(safeRemark)
                .createdAt(LocalDateTime.now())
                .build();

        order = orderRepository.save(order);
        log.info("订单创建成功: orderNo={}, pickupCode={}", orderNo, pickupCode);

        try {
            boolean printed = labelPrinterService.printOrderLabel(order);
            if (!printed) {
                log.warn("订单标签打印失败，但不影响订单创建: orderNo={}", orderNo);
            }
        } catch (Throwable t) {
            log.error("打印标签发生严重异常，但不影响订单创建: orderNo={}", orderNo, t);
        }

        return convertToResponse(order);
    }

    @Override
    public OrderResponse getOrderByPickupCode(String pickupCode) {
        CoffeeOrder order = orderRepository.findByPickupCode(pickupCode)
                .orElseThrow(() -> new RuntimeException("订单不存在"));
        return convertToResponse(order);
    }

    @Override
    public OrderResponse getOrderById(Long id) {
        CoffeeOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("订单不存在"));
        return convertToResponse(order);
    }

    @Override
    public List<OrderResponse> getPendingOrders() {
        List<CoffeeOrder> orders = orderRepository.findByStatusOrderByCreatedAtAsc(
                CoffeeOrder.OrderStatus.PENDING);
        return orders.stream().map(this::convertToResponse).collect(Collectors.toList());
    }

    @Override
    public List<OrderResponse> getActiveOrders() {
        List<CoffeeOrder> orders = orderRepository.findByStatusesOrderByCreatedAtAsc(
                Arrays.asList(CoffeeOrder.OrderStatus.PENDING, CoffeeOrder.OrderStatus.MAKING));
        return orders.stream().map(this::convertToResponse).collect(Collectors.toList());
    }

    @Override
    public List<OrderResponse> getAllOrders() {
        List<CoffeeOrder> orders = orderRepository.findAll();
        return orders.stream().map(this::convertToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public OrderResponse startMaking(Long orderId) {
        CoffeeOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        if (order.getStatus() != CoffeeOrder.OrderStatus.PENDING) {
            throw new RuntimeException("订单状态不正确，无法开始制作");
        }

        order.setStatus(CoffeeOrder.OrderStatus.MAKING);
        order.setStartedAt(LocalDateTime.now());
        order = orderRepository.save(order);

        log.info("订单开始制作: orderNo={}", order.getOrderNo());

        try {
            OrderNotification notification = OrderNotification.orderStarted(
                    order.getPickupCode(), order.getOrderNo(), order.getCoffeeType());
            notificationManager.sendNotification(notification);
        } catch (Throwable t) {
            log.error("发送开始制作通知失败，但不影响订单流程: orderNo={}", order.getOrderNo(), t);
        }

        return convertToResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse completeOrder(Long orderId) {
        CoffeeOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("订单不存在"));

        if (order.getStatus() != CoffeeOrder.OrderStatus.MAKING) {
            throw new RuntimeException("订单状态不正确，无法完成制作");
        }

        order.setStatus(CoffeeOrder.OrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        order = orderRepository.save(order);

        log.info("订单制作完成: orderNo={}", order.getOrderNo());

        try {
            OrderNotification notification = OrderNotification.orderReady(
                    order.getPickupCode(), order.getOrderNo(), order.getCoffeeType());
            notificationManager.sendNotification(notification);
            log.info("已发送取餐通知: pickupCode={}", order.getPickupCode());
        } catch (Throwable t) {
            log.error("发送取餐通知失败，但不影响订单流程: orderNo={}", order.getOrderNo(), t);
        }

        return convertToResponse(order);
    }

    private String generateOrderNo() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int random = RANDOM.nextInt(9000) + 1000;
        return "CF" + dateStr + random;
    }

    private String generatePickupCode() {
        String code;
        do {
            int num = RANDOM.nextInt(900) + 100;
            char letter = (char) ('A' + RANDOM.nextInt(26));
            code = letter + String.valueOf(num);
        } while (orderRepository.existsByPickupCode(code));
        return code;
    }

    private double calculatePrice(String coffeeType) {
        switch (coffeeType) {
            case "AMERICANO":
                return 22.0;
            case "LATTE":
                return 28.0;
            default:
                return 25.0;
        }
    }

    private OrderResponse convertToResponse(CoffeeOrder order) {
        OrderResponse response = new OrderResponse();
        response.setId(order.getId());
        response.setOrderNo(order.getOrderNo());
        response.setPickupCode(order.getPickupCode());
        response.setCoffeeType(order.getCoffeeType());
        response.setIced(order.getIced());
        response.setLessSugar(order.getLessSugar());
        response.setStatus(order.getStatus().name());
        response.setPrice(order.getPrice());
        response.setRemark(order.getRemark());
        response.setCreatedAt(order.getCreatedAt());
        response.setStartedAt(order.getStartedAt());
        response.setCompletedAt(order.getCompletedAt());
        return response;
    }
}
