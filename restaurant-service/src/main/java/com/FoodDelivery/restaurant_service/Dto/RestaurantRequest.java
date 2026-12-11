package com.FoodDelivery.restaurant_service.Dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RestaurantRequest(@NotBlank @Size(max = 255) String name, @NotBlank @Size(max = 255) String cuisine,
		@NotBlank @Size(max = 255) String city, @NotBlank @Size(max = 255) String address,
		@Size(max = 500) @Pattern(regexp = "^(https?://\\S+)?$", message = "imageUrl must start with http:// or https://") String imageUrl) {
}