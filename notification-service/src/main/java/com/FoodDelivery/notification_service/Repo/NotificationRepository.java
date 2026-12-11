package com.FoodDelivery.notification_service.Repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.FoodDelivery.notification_service.Model.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

	boolean existsByEventId(String eventId);

	List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);

	List<Notification> findByUserIdAndReadFalseOrderByCreatedAtDesc(Long userId);

	List<Notification> findByUserIdAndOrderIdOrderByCreatedAtDesc(Long userId, Long orderId);

	Optional<Notification> findByIdAndUserId(Long id, Long userId);

	long countByUserIdAndReadFalse(Long userId);
}
