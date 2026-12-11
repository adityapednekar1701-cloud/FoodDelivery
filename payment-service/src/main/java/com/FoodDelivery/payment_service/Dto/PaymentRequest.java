package com.FoodDelivery.payment_service.Dto;

import java.math.BigDecimal;

import com.FoodDelivery.payment_service.Model.PaymentMethod;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PaymentRequest(@NotNull Long orderId,
		@NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount, @NotNull PaymentMethod method) {
}