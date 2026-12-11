// RazorpayConfirmRequest.java  (what the browser sends)
package com.FoodDelivery.order_service.Dto;

import jakarta.validation.constraints.NotBlank;

public record RazorpayConfirmRequest(@NotBlank String razorpayOrderId, @NotBlank String razorpayPaymentId,
		@NotBlank String razorpaySignature) {
}