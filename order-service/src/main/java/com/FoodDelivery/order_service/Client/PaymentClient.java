package com.FoodDelivery.order_service.Client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.FoodDelivery.order_service.Dto.PaymentRequest;
import com.FoodDelivery.order_service.Dto.PaymentResponse;
import com.FoodDelivery.order_service.Dto.RazorpayOrderRequest;
import com.FoodDelivery.order_service.Dto.RazorpayOrderResponse;
import com.FoodDelivery.order_service.Dto.RazorpayVerifyRequest;

@FeignClient(name = "PAYMENT-SERVICE")
public interface PaymentClient {

	@PostMapping("/api/payments")
	PaymentResponse makePayment(@RequestHeader("X-User-Id") Long userId,
			@RequestHeader("Idempotency-Key") String idempotencyKey, @RequestBody PaymentRequest request);

	@PostMapping("/api/payments/{paymentId}/refund")
	PaymentResponse refund(@RequestHeader("X-User-Id") Long userId, @PathVariable("paymentId") Long paymentId);

	@PostMapping("/api/payments/razorpay/orders")
	RazorpayOrderResponse createRazorpayOrder(@RequestHeader("X-User-Id") Long userId,
			@RequestHeader("Idempotency-Key") String idempotencyKey, @RequestBody RazorpayOrderRequest request);

	@PostMapping("/api/payments/razorpay/verify")
	PaymentResponse verifyRazorpay(@RequestHeader("X-User-Id") Long userId, @RequestBody RazorpayVerifyRequest request);
}
