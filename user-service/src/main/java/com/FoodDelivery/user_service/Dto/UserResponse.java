package com.FoodDelivery.user_service.Dto;

import com.FoodDelivery.user_service.Model.Users;

public record UserResponse(Long userId, String userName, String userEmail, Users.Role role) {

	public static UserResponse from(Users user) {
		return new UserResponse(user.getUserId(), user.getUserName(), user.getUserEmail(), user.getRole());
	}
}
