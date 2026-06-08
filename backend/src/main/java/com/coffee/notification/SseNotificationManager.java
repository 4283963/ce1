package com.coffee.notification;

import com.coffee.dto.OrderNotification;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class SseNotificationManager {

    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public SseNotificationManager() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public SseEmitter subscribe(String pickupCode) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);

        emitter.onCompletion(() -> {
            log.debug("SSE 连接完成: pickupCode={}", pickupCode);
            emitters.remove(pickupCode, emitter);
        });

        emitter.onTimeout(() -> {
            log.debug("SSE 连接超时: pickupCode={}", pickupCode);
            emitters.remove(pickupCode, emitter);
        });

        emitter.onError(e -> {
            log.debug("SSE 连接错误: pickupCode={}, error={}", pickupCode, e.getMessage());
            emitters.remove(pickupCode, emitter);
        });

        SseEmitter oldEmitter = emitters.put(pickupCode, emitter);
        if (oldEmitter != null) {
            try {
                oldEmitter.complete();
            } catch (Exception e) {
                log.debug("关闭旧 SSE 连接失败", e);
            }
        }

        log.info("新的 SSE 订阅: pickupCode={}, 当前订阅数={}", pickupCode, emitters.size());

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("{\"status\":\"connected\",\"pickupCode\":\"" + pickupCode + "\"}"));
        } catch (IOException e) {
            log.warn("发送连接确认消息失败", e);
        }

        return emitter;
    }

    public void sendNotification(OrderNotification notification) {
        String pickupCode = notification.getPickupCode();
        SseEmitter emitter = emitters.get(pickupCode);

        if (emitter == null) {
            log.debug("没有找到订阅者，跳过通知: pickupCode={}", pickupCode);
            return;
        }

        try {
            String json = objectMapper.writeValueAsString(notification);

            emitter.send(SseEmitter.event()
                    .name("notification")
                    .data(json));

            log.info("已发送通知: pickupCode={}, type={}", pickupCode, notification.getType());

            if ("ORDER_READY".equals(notification.getType())) {
                try {
                    emitter.complete();
                } catch (Exception e) {
                    log.debug("完成 SSE 连接失败", e);
                }
                emitters.remove(pickupCode, emitter);
            }

        } catch (IOException e) {
            log.warn("发送通知失败，移除订阅者: pickupCode={}", pickupCode, e);
            emitters.remove(pickupCode, emitter);
            try {
                emitter.completeWithError(e);
            } catch (Exception ex) {
                log.debug("关闭异常 SSE 连接失败", ex);
            }
        }
    }

    public void broadcast(OrderNotification notification) {
        log.info("广播通知: type={}, 订阅数={}", notification.getType(), emitters.size());

        for (Map.Entry<String, SseEmitter> entry : emitters.entrySet()) {
            try {
                String json = objectMapper.writeValueAsString(notification);
                entry.getValue().send(SseEmitter.event()
                        .name("notification")
                        .data(json));
            } catch (Exception e) {
                log.debug("发送广播通知失败: pickupCode={}", entry.getKey(), e);
                emitters.remove(entry.getKey());
            }
        }
    }

    public int getSubscriberCount() {
        return emitters.size();
    }

    public boolean hasSubscriber(String pickupCode) {
        return emitters.containsKey(pickupCode);
    }
}
