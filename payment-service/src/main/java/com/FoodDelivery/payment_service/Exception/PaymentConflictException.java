package com.FoodDelivery.payment_service.Exception;

public class PaymentConflictException extends RuntimeException {
	public PaymentConflictException(String message) {
		super(message);
	}
}
