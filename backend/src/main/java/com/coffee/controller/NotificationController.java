package com.coffee.controller;

import com.coffee.dto.ApiResponse;
import com.coffee.notification.SseNotificationManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Slf4j
@RestController
@RequestMapping("/api/notification")
@RequiredArgsConstructor
public class NotificationController {

    private final SseNotificationManager notificationManager;

    @GetMapping(value = "/subscribe/{pickupCode}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@PathVariable String pickupCode) {
        log.info("收到订阅请求: pickupCode={}", pickupCode);
        return notificationManager.subscribe(pickupCode);
    }

    @GetMapping("/count")
    public ApiResponse<Integer> getSubscriberCount() {
        return ApiResponse.success(notificationManager.getSubscriberCount());
    }
}
