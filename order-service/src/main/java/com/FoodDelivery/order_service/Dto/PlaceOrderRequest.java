package com.FoodDelivery.order_service.Dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PlaceOrderRequest(@NotNull Long restaurantId, @NotBlank @Size(max = 255) String deliveryAddress,
		@NotEmpty @Size(max = 50) @Valid List<OrderItemRequest> items) {
}