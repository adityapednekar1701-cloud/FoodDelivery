package com.FoodDelivery.order_service.Client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.FoodDelivery.order_service.Dto.PaymentRequest;
import com.FoodDelivery.order_service.Dto.PaymentResponse;
import com.FoodDelivery.order_service.Dto.RazorpayOrderRequest;
import com.FoodDelivery.order_service.Dto.RazorpayOrderResponse;
import com.FoodDelivery.order_service.Dto.RazorpayVerifyRequest;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

@Component
public class PaymentGateway {

	private static final Logger log = LoggerFactory.getLogger(PaymentGateway.class);
	private final PaymentClient paymentClient;

	public PaymentGateway(PaymentClient paymentClient) {
		this.paymentClient = paymentClient;
	}

	@CircuitBreaker(name = "paymentService", fallbackMethod = "paymentFallback")
	public PaymentResponse charge(Long userId, String idempotencyKey, PaymentRequest request) {
		return paymentClient.makePayment(userId, idempotencyKey, request);
	}

	@CircuitBreaker(name = "paymentService")
	public PaymentResponse refund(Long userId, Long paymentId) {
		return paymentClient.refund(userId, paymentId);
	}

	// Fallback runs when payment-service times out, is down, or returns 5xx
	public PaymentResponse paymentFallback(Long userId, String idempotencyKey, PaymentRequest request, Throwable ex) {
		// Re-throw 4xx business conflicts (e.g., 409 already paid) so they are not
		// swallowed as pending
		if (ex instanceof FeignException fe && fe.status() >= 400 && fe.status() < 500) {
			throw fe;
		}
		log.warn("Payment service unavailable for order {}: {}", request.orderId(), ex.getMessage());
		return new PaymentResponse(null, request.orderId(), request.amount(), "PENDING", null,
				"Payment service temporarily unavailable; payment pending");
	}

	// No fallback: checkout can't start without a real Razorpay order, so let the
	// error surface
	@CircuitBreaker(name = "paymentService")
	public RazorpayOrderResponse createRazorpayOrder(Long userId, String idempotencyKey, RazorpayOrderRequest request) {
		return paymentClient.createRazorpayOrder(userId, idempotencyKey, request);
	}

	@CircuitBreaker(name = "paymentService")
	public PaymentResponse verifyRazorpay(Long userId, RazorpayVerifyRequest request) {
		return paymentClient.verifyRazorpay(userId, request);
	}
}
