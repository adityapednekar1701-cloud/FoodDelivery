package com.FoodDelivery.user_service.Dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String userEmail, @NotBlank String userPassword) {
}
