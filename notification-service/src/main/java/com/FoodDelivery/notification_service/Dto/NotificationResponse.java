package com.FoodDelivery.notification_service.Dto;

import java.time.LocalDateTime;

import com.FoodDelivery.notification_service.Model.Notification;
import com.FoodDelivery.notification_service.Model.NotificationChannel;
import com.FoodDelivery.notification_service.Model.NotificationType;

public record NotificationResponse(Long id, String eventId, Long orderId, NotificationType type,
		NotificationChannel channel, String message, boolean read, LocalDateTime createdAt) {
	public static NotificationResponse from(Notification n) {
		return new NotificationResponse(n.getId(), n.getEventId(), n.getOrderId(), n.getType(), n.getChannel(),
				n.getMessage(), n.isRead(), n.getCreatedAt());
	}
}
