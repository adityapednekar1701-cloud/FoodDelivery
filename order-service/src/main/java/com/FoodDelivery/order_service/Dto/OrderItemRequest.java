package com.FoodDelivery.order_service.Dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderItemRequest(@NotNull(message = "menuItemId is required") Long menuItemId,
		@Min(value = 1, message = "quantity must be at least 1") @Max(value = 50, message = "quantity cannot exceed 50") int quantity) {
}
