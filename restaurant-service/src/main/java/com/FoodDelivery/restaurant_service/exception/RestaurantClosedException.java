package com.FoodDelivery.restaurant_service.exception;

public class RestaurantClosedException extends RuntimeException {
	public RestaurantClosedException(String message) {
		super(message);
	}
}
