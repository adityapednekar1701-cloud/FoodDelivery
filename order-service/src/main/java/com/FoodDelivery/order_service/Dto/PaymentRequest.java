package com.FoodDelivery.order_service.Dto;

import java.math.BigDecimal;

public record PaymentRequest(Long orderId, BigDecimal amount, PaymentMethod method) {
}
