package com.FoodDelivery.order_service.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.FoodDelivery.order_service.Dto.OrderResponse;
import com.FoodDelivery.order_service.Dto.PayOrderResponse;
import com.FoodDelivery.order_service.Dto.PaymentMethod;
import com.FoodDelivery.order_service.Dto.PlaceOrderRequest;
import com.FoodDelivery.order_service.Dto.RazorpayConfirmRequest;
import com.FoodDelivery.order_service.Dto.RazorpayOrderResponse;
import com.FoodDelivery.order_service.Model.OrderStatus;
import com.FoodDelivery.order_service.Service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

	private final OrderService service;

	public OrderController(OrderService service) {
		this.service = service;
	}

	@PostMapping
	public ResponseEntity<OrderResponse> placeOrder(@RequestHeader("X-User-Id") Long userId,
			@RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody PlaceOrderRequest request) {
		checkKey(idempotencyKey);
		return ResponseEntity.status(HttpStatus.CREATED).body(service.placeOrder(userId, idempotencyKey, request));
	}

	@PostMapping("/{id}/pay")
	public PayOrderResponse pay(@RequestHeader("X-User-Id") Long userId,
			@RequestHeader("Idempotency-Key") String idempotencyKey, @PathVariable Long id,
			@RequestParam PaymentMethod method) {
		checkKey(idempotencyKey);
		return service.payOrder(userId, id, method, idempotencyKey);
	}

	@GetMapping("/{id}")
	public OrderResponse get(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		return service.getOrder(userId, id);
	}

	@GetMapping
	public List<OrderResponse> list(@RequestHeader("X-User-Id") Long userId,
			@RequestParam(required = false) OrderStatus status) {
		return service.getUserOrders(userId, status);
	}

	@PatchMapping("/{id}/status")
	public OrderResponse changeStatus(@PathVariable Long id, @RequestParam OrderStatus status) {
		return service.updateOrderStatus(id, status);
	}

	@PostMapping("/{id}/cancel")
	public OrderResponse cancel(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
		return service.cancelOrder(userId, id);
	}

	@PostMapping("/{id}/pay/razorpay")
	public RazorpayOrderResponse initiateRazorpay(@RequestHeader("X-User-Id") Long userId,
			@RequestHeader("Idempotency-Key") String idempotencyKey, @PathVariable Long id) {
		checkKey(idempotencyKey);
		return service.initiateRazorpayPayment(userId, id, idempotencyKey);
	}

	@PostMapping("/{id}/pay/razorpay/confirm")
	public PayOrderResponse confirmRazorpay(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id,
			@Valid @RequestBody RazorpayConfirmRequest request) {
		return service.confirmRazorpayPayment(userId, id, request);
	}

	private static void checkKey(String key) {
		if (key.isBlank() || key.length() > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key must be 1-100 characters");
		}
	}
}
