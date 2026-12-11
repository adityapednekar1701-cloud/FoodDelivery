package com.FoodDelivery.user_service.Exception;

public class UserConflictException extends RuntimeException {
	public UserConflictException(String message) {
		super(message);
	}
}
