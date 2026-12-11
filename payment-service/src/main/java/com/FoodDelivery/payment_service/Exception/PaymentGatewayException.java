// PaymentGatewayException.java
package com.FoodDelivery.payment_service.Exception;

public class PaymentGatewayException extends RuntimeException {
	public PaymentGatewayException(String message, Throwable cause) {
		super(message, cause);
	}
}