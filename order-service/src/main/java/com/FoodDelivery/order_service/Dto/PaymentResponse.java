package com.FoodDelivery.order_service.Dto;

import java.math.BigDecimal;

public record PaymentResponse(Long id, Long orderId, BigDecimal amount, String status, String transactionRef,
		String failureReason) {
}
