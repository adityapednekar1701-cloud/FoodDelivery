package com.FoodDelivery.payment_service.Dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.FoodDelivery.payment_service.Model.PaymentMethod;
import com.FoodDelivery.payment_service.Model.PaymentStatus;

public record PaymentResponse(Long id, Long orderId, Long userId, BigDecimal amount, String currency,
		PaymentMethod method, PaymentStatus status, String transactionRef, String failureReason,
		LocalDateTime createdAt) {
}
