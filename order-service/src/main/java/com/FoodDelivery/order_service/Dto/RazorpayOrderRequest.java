// RazorpayOrderRequest.java
package com.FoodDelivery.order_service.Dto;

import java.math.BigDecimal;

public record RazorpayOrderRequest(Long orderId, BigDecimal amount) {
}