// PaymentVerificationException.java
package com.FoodDelivery.payment_service.Exception;

public class PaymentVerificationException extends RuntimeException {
	public PaymentVerificationException(String message) {
		super(message);
	}
}