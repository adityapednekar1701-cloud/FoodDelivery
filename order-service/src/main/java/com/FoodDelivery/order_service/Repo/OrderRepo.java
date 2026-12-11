package com.FoodDelivery.order_service.Repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.FoodDelivery.order_service.Model.Order;
import com.FoodDelivery.order_service.Model.OrderStatus;

import jakarta.persistence.LockModeType;

public interface OrderRepo extends JpaRepository<Order, Long> {

	Optional<Order> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

	Optional<Order> findByIdAndUserId(Long id, Long userId);

	List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

	List<Order> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, OrderStatus status);

	// SELECT ... FOR UPDATE: serialises status changes (browser callback, Kafka
	// consumer, cancel, admin)
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select o from Order o where o.id = :id")
	Optional<Order> findForUpdate(@Param("id") Long id);
}