package com.FoodDelivery.order_service.Dto;

import java.math.BigDecimal;

public record OrderItemResponse(Long menuItemId, String itemName, BigDecimal unitPrice, int quantity,
		BigDecimal lineTotal) {
}
