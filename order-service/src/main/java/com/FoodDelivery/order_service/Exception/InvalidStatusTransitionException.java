package com.FoodDelivery.order_service.Exception;

public class InvalidStatusTransitionException extends RuntimeException {

	public InvalidStatusTransitionException(String message) {
		super(message);
	}
}
