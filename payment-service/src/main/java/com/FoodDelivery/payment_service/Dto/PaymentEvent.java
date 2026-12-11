package com.FoodDelivery.payment_service.Dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentEvent(String eventId, String eventType, Long paymentId, Long orderId, Long userId,
		String razorpayPaymentId, BigDecimal amount, Instant occurredAt) {

	public static final String PAYMENT_CAPTURED = "PAYMENT_CAPTURED";
}