package com.FoodDelivery.payment_service.Model;

public enum PaymentStatus {
	PENDING, SUCCESS, FAILED, REFUNDED;

	public boolean canMoveTo(PaymentStatus next) {
		return switch (this) {
		case PENDING -> next == SUCCESS || next == FAILED;
		case SUCCESS -> next == REFUNDED;
		case FAILED, REFUNDED -> false;
		};
	}
}
