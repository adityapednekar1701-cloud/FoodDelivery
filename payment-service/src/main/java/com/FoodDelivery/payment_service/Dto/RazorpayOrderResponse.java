// RazorpayOrderResponse.java  (amount is in paise)
package com.FoodDelivery.payment_service.Dto;

public record RazorpayOrderResponse(Long paymentId, String razorpayOrderId, String keyId, long amount,
		String currency) {
}