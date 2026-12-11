package com.FoodDelivery.payment_service.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.FoodDelivery.payment_service.Dto.PaymentRequest;
import com.FoodDelivery.payment_service.Dto.PaymentResponse;
import com.FoodDelivery.payment_service.Dto.RazorpayOrderRequest;
import com.FoodDelivery.payment_service.Dto.RazorpayOrderResponse;
import com.FoodDelivery.payment_service.Dto.RazorpayVerifyRequest;
import com.FoodDelivery.payment_service.Model.PaymentStatus;
import com.FoodDelivery.payment_service.Service.PaymentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

	private final PaymentService service;

	public PaymentController(PaymentService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<PaymentResponse> pay(@RequestHeader("X-User-Id") Long userId,
			@RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody PaymentRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(service.makePayment(userId, idempotencyKey, request));
	}

	@GetMapping("/{id}")
	public PaymentResponse get(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		return service.getPayment(userId, id);
	}

	@GetMapping("/order/{orderId}")
	public List<PaymentResponse> getByOrder(@RequestHeader("X-User-Id") Long userId, @PathVariable Long orderId) {
		return service.getPaymentsByOrder(userId, orderId);
	}

	@GetMapping
	public List<PaymentResponse> list(@RequestHeader("X-User-Id") Long userId,
			@RequestParam(required = false) PaymentStatus status) {
		return service.getUserPayments(userId, status);
	}

	@PostMapping("/{id}/refund")
	public PaymentResponse refund(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		return service.refundPayment(userId, id);
	}

	// Internal only: the gateway already blocks non-GET /api/payments from outside
	@PostMapping("/razorpay/orders")
	public ResponseEntity<RazorpayOrderResponse> createRazorpayOrder(@RequestHeader("X-User-Id") Long userId,
			@RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody RazorpayOrderRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(service.createRazorpayOrder(userId, idempotencyKey, request));
	}

	@PostMapping("/razorpay/verify")
	public PaymentResponse verifyRazorpay(@RequestHeader("X-User-Id") Long userId,
			@Valid @RequestBody RazorpayVerifyRequest request) {
		return service.verifyRazorpayPayment(userId, request);
	}
}
