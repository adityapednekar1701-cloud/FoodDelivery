package com.FoodDelivery.restaurant_service.Dto;

import java.math.BigDecimal;

public record MenuItemResponse(Long id, Long restaurantId, String name, String description, BigDecimal price,
		boolean veg, boolean available, String imageUrl) {
}
