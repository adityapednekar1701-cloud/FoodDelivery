// RazorpayVerifyRequest.java
package com.FoodDelivery.order_service.Dto;

public record RazorpayVerifyRequest(Long orderId, String razorpayOrderId, String razorpayPaymentId,
		String razorpaySignature) {
}