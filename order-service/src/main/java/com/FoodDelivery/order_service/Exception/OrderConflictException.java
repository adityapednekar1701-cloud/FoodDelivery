package com.FoodDelivery.order_service.Exception;

public class OrderConflictException extends RuntimeException {
	public OrderConflictException(String message) {
		super(message);
	}
}