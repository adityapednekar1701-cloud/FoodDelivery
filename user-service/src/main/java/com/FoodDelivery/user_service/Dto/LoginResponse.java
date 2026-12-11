package com.FoodDelivery.user_service.Dto;

public record LoginResponse(String token) {

	public static LoginResponse from(String token) {
		return new LoginResponse(token);
	}
}
