package com.FoodDelivery.notification_service.Controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import com.FoodDelivery.notification_service.Dto.NotificationResponse;
import com.FoodDelivery.notification_service.Service.NotificationService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

	private final NotificationService notificationService;

	public NotificationController(NotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@GetMapping
	public List<NotificationResponse> getNotifications(@RequestHeader("X-User-Id") Long userId,
			@RequestParam(required = false) Boolean unread) {
		return notificationService.getUserNotifications(userId, unread);
	}

	@GetMapping("/order/{orderId}")
	public List<NotificationResponse> getNotificationsByOrder(@RequestHeader("X-User-Id") Long userId,
			@PathVariable Long orderId) {
		return notificationService.getOrderNotifications(userId, orderId);
	}

	@PatchMapping("/{id}/read")
	public NotificationResponse markAsRead(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		return notificationService.markAsRead(userId, id);
	}

	@GetMapping("/unread-count")
	public Map<String, Long> getUnreadCount(@RequestHeader("X-User-Id") Long userId) {
		return Map.of("unreadCount", notificationService.getUnreadCount(userId));
	}
}
