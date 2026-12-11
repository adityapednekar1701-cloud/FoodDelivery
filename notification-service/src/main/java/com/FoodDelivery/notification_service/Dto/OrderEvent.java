package com.FoodDelivery.notification_service.Dto;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderEvent(String eventId, String eventType, Long orderId, Long userId, Long restaurantId,
		BigDecimal totalAmount, Instant occurredAt) {
}
