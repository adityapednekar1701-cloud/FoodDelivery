package com.FoodDelivery.restaurant_service.Dto;

import java.util.List;

public record ValidateItemsResponse(Long restaurantId, boolean restaurantOpen, List<ItemValidationResponse> items) {
}
