package com.FoodDelivery.order_service.Dto;

import com.FoodDelivery.order_service.Model.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(Long id, Long userId, Long restaurantId, OrderStatus status, BigDecimal totalAmount,
		String deliveryAddress, LocalDateTime createdAt, List<OrderItemResponse> items) {
}
