package com.FoodDelivery.payment_service.Repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.FoodDelivery.payment_service.Model.Payment;
import com.FoodDelivery.payment_service.Model.PaymentMethod;
import com.FoodDelivery.payment_service.Model.PaymentStatus;

public interface PaymentRepo extends JpaRepository<Payment, Long> {

	Optional<Payment> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

	Optional<Payment> findByIdAndUserId(Long id, Long userId);

	boolean existsByOrderIdAndStatus(Long orderId, PaymentStatus status);

	// "is there ANOTHER successful payment for this order?" (excludes the payment
	// being settled)
	boolean existsByOrderIdAndStatusAndIdNot(Long orderId, PaymentStatus status, Long id);

	List<Payment> findByOrderIdAndUserIdOrderByCreatedAtDesc(Long orderId, Long userId);

	List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);

	List<Payment> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, PaymentStatus status);

	Optional<Payment> findByRazorpayOrderIdAndUserId(String razorpayOrderId, Long userId);

	Optional<Payment> findFirstByOrderIdAndUserIdAndMethodAndStatusOrderByIdDesc(Long orderId, Long userId,
			PaymentMethod method, PaymentStatus status);

	Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
}