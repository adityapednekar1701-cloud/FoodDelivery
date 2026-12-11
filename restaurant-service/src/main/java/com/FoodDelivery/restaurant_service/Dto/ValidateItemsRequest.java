package com.FoodDelivery.restaurant_service.Dto;

import java.util.List;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record ValidateItemsRequest(@NotNull(message = "restaurantId is required") Long restaurantId,
		@NotEmpty(message = "itemIds must not be empty") List<@NotNull Long> itemIds) {
}
