// RazorpayVerifyRequest.java
package com.FoodDelivery.payment_service.Dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RazorpayVerifyRequest(@NotNull Long orderId, @NotBlank String razorpayOrderId,
		@NotBlank String razorpayPaymentId, @NotBlank String razorpaySignature) {
}