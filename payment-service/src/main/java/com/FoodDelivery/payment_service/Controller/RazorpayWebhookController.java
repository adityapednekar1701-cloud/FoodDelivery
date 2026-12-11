package com.FoodDelivery.payment_service.Controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.FoodDelivery.payment_service.Service.RazorpayWebhookService;

@RestController
@RequestMapping("/api/payments/razorpay")
public class RazorpayWebhookController {

	private final RazorpayWebhookService service;

	public RazorpayWebhookController(RazorpayWebhookService service) {
		this.service = service;
	}

	// Public at the gateway; protected by the HMAC signature, not by a JWT
	@PostMapping("/webhook")
	public ResponseEntity<Void> webhook(@RequestBody byte[] body,
			@RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
		service.handle(body, signature);
		return ResponseEntity.ok().build();
	}
}