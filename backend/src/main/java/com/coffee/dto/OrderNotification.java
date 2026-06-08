package com.coffee.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class OrderNotification {

    private String type;
    private String pickupCode;
    private String orderNo;
    private String coffeeType;
    private String message;
    private LocalDateTime timestamp;

    public static OrderNotification orderReady(String pickupCode, String orderNo, String coffeeType) {
        OrderNotification notification = new OrderNotification();
        notification.setType("ORDER_READY");
        notification.setPickupCode(pickupCode);
        notification.setOrderNo(orderNo);
        notification.setCoffeeType(coffeeType);
        notification.setMessage("您的咖啡已经做好啦，请到前台取餐！");
        notification.setTimestamp(LocalDateTime.now());
        return notification;
    }

    public static OrderNotification orderStarted(String pickupCode, String orderNo, String coffeeType) {
        OrderNotification notification = new OrderNotification();
        notification.setType("ORDER_STARTED");
        notification.setPickupCode(pickupCode);
        notification.setOrderNo(orderNo);
        notification.setCoffeeType(coffeeType);
        notification.setMessage("咖啡师正在为您制作中...");
        notification.setTimestamp(LocalDateTime.now());
        return notification;
    }
}
