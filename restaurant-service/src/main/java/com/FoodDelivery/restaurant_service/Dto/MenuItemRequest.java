package com.FoodDelivery.restaurant_service.Dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MenuItemRequest(@NotBlank @Size(max = 255) String name, @Size(max = 255) String description,
		@NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal price, boolean veg,
		@Size(max = 500) @Pattern(regexp = "^(https?://\\S+)?$", message = "imageUrl must start with http:// or https://") String imageUrl) {
}