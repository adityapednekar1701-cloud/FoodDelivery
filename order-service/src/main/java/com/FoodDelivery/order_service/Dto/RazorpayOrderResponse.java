// RazorpayOrderResponse.java
package com.FoodDelivery.order_service.Dto;

public record RazorpayOrderResponse(Long paymentId, String razorpayOrderId, String keyId, long amount,
		String currency) {
}