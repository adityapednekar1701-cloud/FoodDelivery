package com.FoodDelivery.notification_service.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.FoodDelivery.notification_service.Dto.NotificationResponse;
import com.FoodDelivery.notification_service.Dto.OrderEvent;
import com.FoodDelivery.notification_service.Model.Notification;
import com.FoodDelivery.notification_service.Model.NotificationChannel;
import com.FoodDelivery.notification_service.Model.NotificationType;
import com.FoodDelivery.notification_service.Repo.NotificationRepository;
import com.FoodDelivery.notification_service.exception.ResourceNotFoundException;

import java.util.List;

@Service
public class NotificationService {

	private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

	private final NotificationRepository repository;

	public NotificationService(NotificationRepository repository) {
		this.repository = repository;
	}

	// no @Transactional on purpose: one write, and the catch below must run outside
	// a transaction
	public void processOrderEvent(OrderEvent event) {
		if (event.eventId() == null || event.eventId().isBlank() || event.eventType() == null || event.orderId() == null
				|| event.userId() == null) {
			throw new IllegalArgumentException("Event is missing required fields");
		}

		if (repository.existsByEventId(event.eventId())) {
			log.info("Duplicate eventId {} ignored.", event.eventId());
			return;
		}

		NotificationType type = NotificationType.valueOf(event.eventType());
		NotificationChannel channel = NotificationChannel.EMAIL;
		String message = buildMessage(type, event);

		Notification notification = new Notification();
		notification.setEventId(event.eventId());
		notification.setUserId(event.userId());
		notification.setOrderId(event.orderId());
		notification.setType(type);
		notification.setChannel(channel);
		notification.setMessage(message);
		notification.setRead(false);

		try {
			repository.saveAndFlush(notification);
		} catch (DataIntegrityViolationException ex) {
			if (repository.existsByEventId(event.eventId())) {
				log.info("Concurrent duplicate eventId {} ignored.", event.eventId());
				return;
			}
			throw ex; // a different constraint failed: surface it, don't hide it
		}

		log.info("[{}] to user {}: {}", channel, event.userId(), message);
	}

	private String buildMessage(NotificationType type, OrderEvent event) {
		return switch (type) {
		case ORDER_PLACED ->
			String.format("Your order #%d has been placed. Total: %.2f", event.orderId(), event.totalAmount());
		case ORDER_PAID ->
			String.format("Payment received for order #%d (%.2f). The restaurant is preparing your food.",
					event.orderId(), event.totalAmount());
		case ORDER_CANCELLED -> String.format("Your order #%d has been cancelled.", event.orderId());
		};
	}

	@Transactional(readOnly = true)
	public List<NotificationResponse> getUserNotifications(Long userId, Boolean unreadOnly) {
		List<Notification> list = Boolean.TRUE.equals(unreadOnly)
				? repository.findByUserIdAndReadFalseOrderByCreatedAtDesc(userId)
				: repository.findByUserIdOrderByCreatedAtDesc(userId);

		return list.stream().map(NotificationResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public List<NotificationResponse> getOrderNotifications(Long userId, Long orderId) {
		return repository.findByUserIdAndOrderIdOrderByCreatedAtDesc(userId, orderId).stream()
				.map(NotificationResponse::from).toList();
	}

	@Transactional
	public NotificationResponse markAsRead(Long userId, Long notificationId) {
		Notification notification = repository.findByIdAndUserId(notificationId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));

		if (!notification.isRead()) {
			notification.setRead(true);
			notification = repository.save(notification);
		}
		return NotificationResponse.from(notification);
	}

	@Transactional(readOnly = true)
	public long getUnreadCount(Long userId) {
		return repository.countByUserIdAndReadFalse(userId);
	}
}
